package net.cjsah.bot.core.data.res;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.util.CodecUtil;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.time.OffsetDateTime;
import java.util.List;

public record GroupMuteInfoResponse(GlobalRule global, List<MemberMute> members) {
    public static final Codec<GroupMuteInfoResponse> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        GlobalRule.CODEC.fieldOf("global_rule").forGetter(GroupMuteInfoResponse::global),
        MemberMute.CODEC.listOf().optionalFieldOf("members", List.of()).forGetter(GroupMuteInfoResponse::members)
    ).apply(instance, GroupMuteInfoResponse::new));

    public record GlobalRule(Mode mode, List<ScheduleRule> scheduleRules, List<RecurringRule> recurringRules) {
        public static final Codec<GlobalRule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Mode.CODEC.fieldOf("mode").forGetter(GlobalRule::mode),
            ScheduleRule.CODEC.listOf().optionalFieldOf("schedule_rules", List.of()).forGetter(GlobalRule::scheduleRules),
            RecurringRule.CODEC.listOf().optionalFieldOf("recurring_rules", List.of()).forGetter(GlobalRule::recurringRules)
        ).apply(instance, GlobalRule::new));

        @RequiredArgsConstructor
        public enum Mode {
            NONE("none"),
            ALWAYS("always"),
            SCHEDULE("schedule"),
            ;

            public static final Codec<Mode> CODEC = CodecUtil.fromEnumValue(Mode.class, it -> it.mode, Codec.STRING);
            private final String mode;
        }
    }

    public record ScheduleRule(String taskId, OffsetDateTime startsAt, OffsetDateTime endsAt, boolean enabled) {
        public static final Codec<ScheduleRule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("task_id").forGetter(ScheduleRule::taskId),
            ExtraCodecs.ISO8601_DATE.fieldOf("start_at").forGetter(ScheduleRule::startsAt),
            ExtraCodecs.ISO8601_DATE.fieldOf("end_at").forGetter(ScheduleRule::endsAt),
            Codec.BOOL.fieldOf("enabled").forGetter(ScheduleRule::enabled)
        ).apply(instance, ScheduleRule::new));
    }

    public record RecurringRule(
        String taskId,
        List<Integer> weekdays,
        String startTime,
        String endTime,
        boolean enabled
    ) {
        public static final Codec<RecurringRule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("task_id").forGetter(RecurringRule::taskId),
            Codec.INT.listOf().optionalFieldOf("weekdays", List.of()).forGetter(RecurringRule::weekdays),
            Codec.STRING.fieldOf("start_time").forGetter(RecurringRule::startTime),
            Codec.STRING.fieldOf("end_time").forGetter(RecurringRule::endTime),
            Codec.BOOL.fieldOf("enabled").forGetter(RecurringRule::enabled)
        ).apply(instance, RecurringRule::new));
    }

    public record MemberMute(
        String id,
        OffsetDateTime expiresAt,
        String username,
        String openid
    ) {
        public static final Codec<MemberMute> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("member_openid").forGetter(MemberMute::id),
            ExtraCodecs.ISO8601_DATE.fieldOf("mute_expire_at").forGetter(MemberMute::expiresAt),
            Codec.STRING.fieldOf("username").forGetter(MemberMute::username),
            Codec.STRING.optionalFieldOf("union_openid", "").forGetter(MemberMute::openid)
        ).apply(instance, MemberMute::new));
    }
}
