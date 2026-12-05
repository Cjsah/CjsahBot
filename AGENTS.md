# AGENTS.md

以下约定适用于整个仓库。

## 项目结构

- CjsahBot V2 是面向 QQ 开放平台的机器人框架，使用 Java 25 和 Gradle Wrapper。
- 主源码位于 `src/main/java/net/cjsah/bot/core/`，入口为 `MainApplication`。`qq` 负责 QQ 网关和 OpenAPI，`plugin` 负责插件加载及生命周期，`event` 负责事件分发，`config` 负责凭据配置。
- 资源文件位于 `src/main/resources/`。修改插件公开接口或启动方式时，同步更新 `README.md` 中受影响的说明和示例。
- 现在是设计开发阶段, 不需要考虑向旧版本兼容

## Java 编码规范

- 所有代码注释均使用中文，包括行注释、块注释和 Javadoc。
- 读写当前对象的实例字段时，优先显式使用 `this.xxx`，例如 `this.client = client;` 或 `this.client.request(...)`。在 `record` 中直接访问组件字段时也遵循此约定。
- 调用当前对象的实例方法时，使用 `this.method(...)`，例如 `this.reconnect()`。方法引用使用 `this::method`。
- 局部变量和参数直接使用变量名。静态成员在本类内可直接引用，跨类引用时使用 `类名.字段名` 或 `类名.方法名(...)`。
- 空的私有无参构造使用 `@NoArgsConstructor(access = AccessLevel.PRIVATE)`。
- 保持现有的 UTF-8 编码和 4 空格缩进。仅在本次新增或修改的代码中应用规范，不顺手批量修改无关代码。
- 不提交真实的 `credential.json`、`appSecret` 或访问令牌，也不要将敏感凭据写入日志。

## 构建与验证

- 在仓库根目录使用 Java 25 执行 Gradle Wrapper。Windows 下编译用 `./gradlew.bat compileJava`，测试用 `./gradlew.bat test`。其他平台将 `./gradlew.bat` 换成 `./gradlew`。项目使用 JUnit Jupiter。
- 测试优先使用模拟数据和隔离的临时目录，不依赖真实 QQ 凭据或线上服务。`runMain` 会在 `run/` 下启动应用，不作为常规测试命令。
- 测试结束后（包括失败或中断）必须删除本次测试生成的所有文件，例如临时测试源码、模拟配置、测试日志、测试报告及其他测试产物。优先使用 JUnit `@TempDir` 或 `finally` 自动清理，并检查有无遗留。清理范围限于本次测试生成的文件和目录。
