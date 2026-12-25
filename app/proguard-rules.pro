# KiwiPocket R8 / ProGuard 规则
#
# Hilt / Room / OkHttp / Retrofit / Compose 均自带 consumer 规则，无需在此重复。
# 以下为 kotlinx.serialization 官方推荐规则（当前代码直接使用 KSP 生成的
# serializer()，理论上都用不到；保留以备将来使用多模块 / 反射式序列化）。

# Keep `Companion` object fields of serializable classes.
# This avoids serializer lookup through `asDynamic`.
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# Keep `serializer()` on companions (even if they have been renamed).
-if @kotlinx.serialization.Serializable class **$Companion
-keepclassmembers class <1> {
    static kotlinx.serialization.KSerializer serializer(...);
}

# Keep `INSTANCES` field of serializable classes (for @Serializable enum / sealed).
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    public static final ** INSTANCES;
}