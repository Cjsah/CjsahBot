package net.cjsah.bot.core.api;

import cn.hutool.core.io.IORuntimeException;
import cn.hutool.core.net.url.UrlBuilder;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.http.HttpException;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.Method;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.config.AppCredential;
import net.cjsah.bot.core.config.AppToken;
import net.cjsah.bot.core.data.BotInfo;
import net.cjsah.bot.core.data.InteractionCode;
import net.cjsah.bot.core.data.req.AccessTokenRequest;
import net.cjsah.bot.core.data.req.GroupJoinReviewRequest;
import net.cjsah.bot.core.data.req.GroupMemberMuteRequest;
import net.cjsah.bot.core.data.req.GroupMembersRemoveRequest;
import net.cjsah.bot.core.data.req.InteractionResponseRequest;
import net.cjsah.bot.core.data.req.MediaUploadPartFinishRequest;
import net.cjsah.bot.core.data.req.MediaUploadPrepareRequest;
import net.cjsah.bot.core.data.req.MediaUploadRequest;
import net.cjsah.bot.core.data.req.MessageBuilder;
import net.cjsah.bot.core.data.req.ShareLinkRequest;
import net.cjsah.bot.core.data.res.FriendInfoResponse;
import net.cjsah.bot.core.data.res.GroupBotStateResponse;
import net.cjsah.bot.core.data.res.GroupInfoResponse;
import net.cjsah.bot.core.data.res.GroupJoinRequest;
import net.cjsah.bot.core.data.res.GroupJoinRequestsResponse;
import net.cjsah.bot.core.data.res.GroupMemberInfo;
import net.cjsah.bot.core.data.res.GroupMembersResponse;
import net.cjsah.bot.core.data.res.GroupMuteInfoResponse;
import net.cjsah.bot.core.data.res.MediaUploadPreparation;
import net.cjsah.bot.core.data.res.MediaUploadResponse;
import net.cjsah.bot.core.data.res.MessageResponse;
import net.cjsah.bot.core.data.res.MuteMember;
import net.cjsah.bot.core.data.res.Page;
import net.cjsah.bot.core.exception.RequestException;
import net.cjsah.bot.core.util.CodecUtil;
import net.cjsah.bot.core.util.ExtraCodecs;
import net.cjsah.bot.core.cache.LazyCache;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.function.UnaryOperator;

@Slf4j
public final class BotApiClient {
    private static final String BASE_URL = "https://api.bot.qq.com";
    private static final int DIRECT_MEDIA_UPLOAD_LIMIT = 4 * 1024 * 1024;
    private static final int MEDIA_MD5_PREFIX_LENGTH = 10_002_432;
    private static final Codec<String> GATEWAY_URL_CODEC = Codec.STRING.fieldOf("url").codec();
    private static final Codec<String> SHARE_URL_CODEC = GATEWAY_URL_CODEC.fieldOf("data").codec();
    private static final Codec<Boolean> REMOVE_RESULT = Codec.STRING.fieldOf("remove_members_result").codec()
        .xmap("success"::equals, it -> it ? "success" : "failed");

    private static final LazyCache<AppCredential> CREDENTIAL_CACHE =
        new LazyCache<>(AppCredential::loadOrCreate, false);

    private BotApiClient() {
    }

    public static AppToken getAccessToken() {
        return CREDENTIAL_CACHE.withValue(credential -> {
            if (credential.hasReusableToken()) {
                log.debug("复用缓存中的 QQ 访问令牌");
                return credential.copyToken();
            }

            credential.requireClientCredentials();
            log.debug("请求新的 QQ 访问令牌");

            var body = new AccessTokenRequest(credential.appId(), credential.appSecret());
            AppToken token = post("/app/getAppAccessToken", body, AppToken.CODEC, false).orThrow();

            AppCredential refreshed = credential.ofToken(token);
            CREDENTIAL_CACHE.set(refreshed);
            log.debug("QQ 访问令牌已刷新");
            return refreshed.copyToken();
        });
    }

    public static String getWebsocketUrl() {
        return get("/gateway", GATEWAY_URL_CODEC).orThrow();
    }

    public static BotInfo getBotInfo() {
        return get("/users/@me", BotInfo.CODEC).orThrow();
    }

    public static FriendInfoResponse getFriendInfo(String userId) {
        return get(userPaths(userId, "info"), FriendInfoResponse.CODEC).orThrow();
    }

    public static MessageResponse sendFriendMessage(String userId, MessageBuilder builder) {
        String path = userPaths(userId, "messages");
        Either<MessageResponse, String> res = post(path, builder, MessageResponse.CODEC);
        res.ifRight(err -> log.warn("发送好友消息失败，用户 OpenID={}，错误信息={}", userId, err));

        return res.orThrow();
    }

    public static void recallFriendMessage(String userId, String messageId) {
        delete(userPaths(userId, "messages", messageId), ExtraCodecs.UNIT).orThrow();
    }

    public static GroupInfoResponse getGroupInfo(String groupId) {
        return get(groupPaths(groupId, "info"), GroupInfoResponse.CODEC).orThrow();
    }

    public static MessageResponse sendGroupMessage(String groupId, MessageBuilder builder) {
        String path = groupPaths(groupId, "messages");
        Either<MessageResponse, String> res = post(path, builder, MessageResponse.CODEC);
        res.ifRight(err -> log.warn("发送群组消息失败，群组 OpenID={}，错误信息={}", groupId, err));

        return res.orThrow();
    }

    public static void recallGroupMessage(String groupId, String messageId) {
        delete(groupPaths(groupId, "messages", messageId), ExtraCodecs.UNIT).orThrow();
    }

    public static String generateShareLink(String callback) {
        return post("/v2/generate_url_link", new ShareLinkRequest(callback), SHARE_URL_CODEC).orThrow();
    }

    public static GroupBotStateResponse getGroupBotState(String groupId) {
        return get(groupPaths(groupId, "bot_state"), GroupBotStateResponse.CODEC).orThrow();
    }

    public static GroupMemberInfo getGroupMember(String groupId, String memberId) {
        return get(groupPaths(groupId, "members", memberId), GroupMemberInfo.CODEC).orThrow();
    }

    public static List<GroupMemberInfo> getGroupMembers(String groupId) {
        return getAllPages(groupPaths(groupId, "members"), GroupMembersResponse.CODEC);
    }

    public static boolean removeGroupMember(String groupId, String memberId) {
        return removeGroupMembers(groupId, List.of(memberId));
    }

    public static boolean removeGroupMembers(String groupId, List<String> memberIds) {
        return post(
            groupPaths(groupId, "batch_remove_members"),
            new GroupMembersRemoveRequest(memberIds),
            REMOVE_RESULT
        ).orThrow();
    }

    public static List<GroupJoinRequest> getGroupJoinRequests(String groupId) {
        return getAllPages(groupPaths(groupId, "join_request_list"), GroupJoinRequestsResponse.CODEC);
    }

    public static void acceptGroupJoinRequest(String groupId, String memberId, String requestId) {
        resolveGroupJoinRequest(groupId, memberId, GroupJoinReviewRequest.accept(requestId));
    }

    public static void rejectGroupJoinRequest(String groupId, String memberId, String requestId, String reason, boolean addToBlacklist) {
        resolveGroupJoinRequest(groupId, memberId, GroupJoinReviewRequest.reject(requestId, reason, addToBlacklist));
    }

    private static void resolveGroupJoinRequest(String groupId, String memberId, GroupJoinReviewRequest body) {
        String endpoint = groupPaths(groupId, "approval_join_request", memberId);
        post(endpoint, body, ExtraCodecs.UNIT).orThrow();
    }

    public static GroupMuteInfoResponse getGroupMuteInfo(String groupId) {
        return get(groupPaths(groupId, "restrict_chat_setting"), GroupMuteInfoResponse.CODEC).orThrow();
    }

    public static void updateGroupMemberMute(String groupId, MuteMember member) {
        updateGroupMemberMute(groupId, List.of(member));
    }

    public static void updateGroupMemberMute(String groupId, List<MuteMember> members) {
        var body = new GroupMemberMuteRequest(members);
        post(groupPaths(groupId, "restrict_chat_setting"), body, ExtraCodecs.UNIT).orThrow();
    }

    public static void interaction(String interactionId, InteractionCode code) {
        put("/interactions/" + interactionId, new InteractionResponseRequest(code), ExtraCodecs.UNIT).orThrow();
    }

    /// start ///

    public static MediaUploadResponse uploadFriendMedia(String userId, int fileType, File file, boolean sendMessage) {
        return uploadMedia(userPaths(userId), fileType, file, sendMessage);
    }

    public static MediaUploadResponse uploadFriendMedia(String userId, int fileType, String fileName, byte[] bytes,
                                                         boolean sendMessage) {
        return uploadMedia(userPaths(userId), fileType, fileName, bytes, sendMessage);
    }

    public static MediaUploadResponse uploadGroupMedia(String groupId, int fileType, File file, boolean sendMessage) {
        return uploadMedia(groupPaths(groupId), fileType, file, sendMessage);
    }

    public static MediaUploadResponse uploadGroupMedia(String groupId, int fileType, String fileName, byte[] bytes,
                                                        boolean sendMessage) {
        return uploadMedia(groupPaths(groupId), fileType, fileName, bytes, sendMessage);
    }

    private static MediaUploadResponse uploadMedia(String endpoint, int fileType, File file, boolean sendMessage) {
        var path = file.toPath();
        if (!Files.isRegularFile(path)) {
            throw new RequestException("上传文件必须是普通文件");
        }

        try {
            long size = Files.size(path);
            if (size <= DIRECT_MEDIA_UPLOAD_LIMIT) {
                try (InputStream input = Files.newInputStream(path)) {
                    byte[] bytes = input.readNBytes(DIRECT_MEDIA_UPLOAD_LIMIT + 1);
                    if (bytes.length <= DIRECT_MEDIA_UPLOAD_LIMIT) {
                        return postMedia(endpoint, MediaUploadRequest.fromBytes(fileType, file.getName(), bytes, sendMessage));
                    }
                }
                throw new RequestException("读取期间上传文件大小发生变化");
            }
            return uploadMultipartMedia(endpoint, fileType, file.getName(), size, () -> Files.newInputStream(path), sendMessage);
        } catch (IOException e) {
            throw new UncheckedIOException("读取上传文件失败", e);
        }
    }

    private static MediaUploadResponse uploadMedia(String endpoint, int fileType, String fileName, byte[] bytes,
                                                   boolean sendMessage) {
        if (bytes.length <= DIRECT_MEDIA_UPLOAD_LIMIT) {
            return postMedia(endpoint, MediaUploadRequest.fromBytes(fileType, fileName, bytes, sendMessage));
        }
        try {
            return uploadMultipartMedia(endpoint, fileType, fileName, bytes.length, () -> new ByteArrayInputStream(bytes), sendMessage);
        } catch (IOException e) {
            throw new UncheckedIOException("读取上传数据失败", e);
        }
    }

    private static MediaUploadResponse uploadMultipartMedia(String endpoint, int fileType, String fileName, long size,
                                                             MediaInput source, boolean sendMessage) throws IOException {
        MediaUploadPrepareRequest request;
        try (InputStream input = source.open()) {
            request = createMediaPreparationRequest(fileType, fileName, size, input);
        }
        MediaUploadPreparation preparation = post(endpoint + "/upload_prepare", request, MediaUploadPreparation.CODEC).orThrow();
        List<MediaUploadPreparation.Part> parts = new ArrayList<>(preparation.parts());
        parts.sort(Comparator.comparingInt(MediaUploadPreparation.Part::index));
        long blockSize = preparation.blockSize();
        if (blockSize <= 0 || parts.size() != Math.ceilDiv(size, blockSize)) {
            throw new RequestException("分片上传方案的分块大小或数量不正确");
        }
        long remaining = size;
        for (int i = 0; i < parts.size(); i++) {
            var part = parts.get(i);
            long expectedSize = Math.min(blockSize, remaining);
            if (part.index() != i || part.blockSize() != expectedSize || expectedSize > Integer.MAX_VALUE) {
                throw new RequestException("分片上传方案的分片序号或大小不正确");
            }
            remaining -= expectedSize;
        }

        MessageDigest partMd5 = SecureUtil.createMessageDigest("MD5");
        try (InputStream input = source.open()) {
            for (var part : parts) {
                byte[] bytes = input.readNBytes((int) part.blockSize());
                if (bytes.length != part.blockSize()) {
                    throw new RequestException("读取期间上传文件大小发生变化");
                }
                String md5 = HexFormat.of().formatHex(partMd5.digest(bytes));
                uploadMediaPart(part.presignedUrl(), bytes);
                var finish = new MediaUploadPartFinishRequest(preparation.uploadId(), part.index(), Long.toString(part.blockSize()), md5);
                post(endpoint + "/upload_part_finish", finish, ExtraCodecs.UNIT).orThrow();
            }
            if (input.read() != -1) {
                throw new RequestException("读取期间上传文件大小发生变化");
            }
        }
        return postMedia(endpoint, MediaUploadRequest.fromUploadId(fileType, fileName, preparation.uploadId(), sendMessage));
    }

    private static MediaUploadPrepareRequest createMediaPreparationRequest(int fileType, String fileName, long size,
                                                                           InputStream input) throws IOException {
        MessageDigest md5 = SecureUtil.createMessageDigest("MD5");
        MessageDigest sha1 = SecureUtil.createMessageDigest("SHA-1");
        MessageDigest prefixMd5 = SecureUtil.createMessageDigest("MD5");
        int prefixRemaining = MEDIA_MD5_PREFIX_LENGTH;
        long readSize = 0;
        byte[] buffer = new byte[8192];
        for (int count; (count = input.read(buffer)) != -1; ) {
            md5.update(buffer, 0, count);
            sha1.update(buffer, 0, count);
            int prefixCount = Math.min(count, prefixRemaining);
            if (prefixCount > 0) {
                prefixMd5.update(buffer, 0, prefixCount);
                prefixRemaining -= prefixCount;
            }
            readSize += count;
        }
        if (readSize != size) {
            throw new RequestException("读取期间上传文件大小发生变化");
        }
        HexFormat hex = HexFormat.of();
        return new MediaUploadPrepareRequest(fileType, Long.toString(size), fileName,
            hex.formatHex(md5.digest()), hex.formatHex(sha1.digest()), hex.formatHex(prefixMd5.digest()));
    }

    private static MediaUploadResponse postMedia(String endpoint, MediaUploadRequest body) {
        return post(endpoint + "/files", body, MediaUploadResponse.CODEC).orThrow();
    }

    private static void uploadMediaPart(String url, byte[] bytes) {
        URI target = URI.create(url);
        if (!"https".equalsIgnoreCase(target.getScheme()) || target.getHost() == null || target.getUserInfo() != null) {
            throw new IllegalArgumentException("预签名上传地址必须是有效的 HTTPS 地址");
        }

        HttpRequest request = HttpRequest.of(UrlBuilder.of(target, null))
            .method(Method.PUT)
            .disableCookie()
            .setFollowRedirects(false)
            .timeout(60000)
            .body(bytes);
        try (HttpResponse response = request.execute()) {
            if (!response.isOk()) {
                throw new RequestException("分片上传失败，HTTP 状态=" + response.getStatus());
            }
        } catch (HttpException | IORuntimeException e) {
            throw new RequestException("分片上传失败，网络错误=" + e.getClass().getSimpleName());
        }
    }

    @FunctionalInterface
    private interface MediaInput {
        InputStream open() throws IOException;
    }

    /// end ///

    private static String userPaths(String userId, String... paths) {
        return paths("/v2/users", userId, paths);
    }

    private static String groupPaths(String groupId, String... paths) {
        return paths("/v2/groups", groupId, paths);
    }

    private static String paths(String prefix, String node, String... paths) {
        StringBuilder builder = new StringBuilder();
        builder.append(prefix);
        builder.append("/").append(node);
        for (String path : paths) {
            builder.append("/");
            builder.append(path);
        }
        return builder.toString();
    }

    private static <T> List<T> getAllPages(String endpoint, Codec<? extends Page<T>> codec) {
        List<T> result = new ArrayList<>();
        String cursor = "";
        do {
            Page<T> page = get(query(endpoint, "cursor", cursor), codec).orThrow();
            result.addAll(page.list());
            cursor = page.nextCursor();
        } while (!cursor.isEmpty());
        return List.copyOf(result);
    }

    private static String query(String path, Object... entries) {
        StringJoiner query = new StringJoiner("&", "?", "");
        query.setEmptyValue("");
        for (int i = 0; i < entries.length; i += 2) {
            String value = Objects.toString(entries[i + 1], "");
            query.add(entries[i] + "=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
        }
        return path + query;
    }

    public static void updateSession(String session) {
        updateCredential(credential -> credential.ofSession(session));
    }

    public static void clearSession() {
        updateCredential(AppCredential::clearSession);
    }

    public static void saveSequence(String sessionId) {
        updateCredential(credential -> credential.saveSequence(sessionId));
    }

    private static void updateCredential(UnaryOperator<AppCredential> update) {
        CREDENTIAL_CACHE.withValue(credential -> {
            CREDENTIAL_CACHE.set(update.apply(credential));
            return null;
        });
    }

    private static <T> Either<T, String> get(String url, Codec<T> codec) {
        AppToken token = getAccessToken();

        HttpRequest request = HttpRequest.get(BASE_URL + url)
            .header("Content-Type", "application/json;charset=UTF-8")
            .header("Authorization", "QQBot " + token.token())
            .timeout(60000);

        return request(request, codec);
    }

    private static <T> Either<T, String> post(String url, ApiRequestBody body, Codec<T> codec) {
        return post(url, body.payload(), codec, true);
    }

    private static <T> Either<T, String> post(String url, ApiRequestBody body, Codec<T> codec, boolean requestToken) {
        return post(url, body.payload(), codec, requestToken);
    }

    private static <T> Either<T, String> post(String url, String body, Codec<T> codec, boolean requestToken) {
        HttpRequest request = HttpRequest.post(BASE_URL + url)
            .header("Content-Type", "application/json;charset=UTF-8")
            .timeout(60000)
            .body(body);

        if (requestToken) {
            AppToken token = getAccessToken();
            request.header("Authorization", "QQBot " + token.token());
        }

        return request(request, codec);
    }

    private static <T> Either<T, String> put(String url, ApiRequestBody body, Codec<T> codec) {
        AppToken token = getAccessToken();

        HttpRequest request = HttpRequest.put(BASE_URL + url)
            .header("Content-Type", "application/json;charset=UTF-8")
            .header("Authorization", "QQBot " + token.token())
            .timeout(60000)
            .body(body.payload());

        return request(request, codec);
    }

    private static <T> Either<T, String> delete(String url, Codec<T> codec) {
        AppToken token = getAccessToken();

        HttpRequest request = HttpRequest.delete(BASE_URL + url)
            .header("Content-Type", "application/json;charset=UTF-8")
            .header("Authorization", "QQBot " + token.token())
            .timeout(60000);

        return request(request, codec);
    }

    private static <T> Either<T, String> request(HttpRequest request, Codec<T> codec) {
        Codec<Either<ErrorMsg, T>> resultCodec = Codec.either(ErrorMsg.CODEC, codec);
        log.debug("发送 QQ Bot API 请求，方法={}，接口={}", request.getMethod(), request.getUrl());
        try (HttpResponse response = request.execute()) {
            log.debug("收到 QQ Bot API 响应，接口={}，HTTP 状态={}", request.getUrl(), response.getStatus());
            String body = new String(response.bodyBytes(), StandardCharsets.UTF_8);
            Either<T, ErrorMsg> either = CodecUtil.decode(resultCodec, body).orThrow().swap();
            either.ifRight(err -> log.warn("QQ Bot API 返回错误，方法={}，接口={}，HTTP 状态={}，错误码={}，错误信息={}",
                request.getMethod(), request.getUrl(), response.getStatus(), err.code(), err.message()));
            return either.mapRight(ErrorMsg::result);
        } catch (Exception e) {
            log.warn("QQ Bot API 请求处理失败，方法={}，接口={}", request.getMethod(), request.getUrl(), e);
            return Either.right(e.getLocalizedMessage());
        }
    }

    public record ErrorMsg(int code, String message) {
        public static final Codec<ErrorMsg> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("code").forGetter(ErrorMsg::code),
            Codec.STRING.fieldOf("message").forGetter(ErrorMsg::message)
        ).apply(instance, ErrorMsg::new));

        public String result() {
            return "[%s]%s".formatted(this.code, this.message);
        }
    }
}
