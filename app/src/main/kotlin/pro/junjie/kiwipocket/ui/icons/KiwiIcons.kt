package pro.junjie.kiwipocket.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Material Symbols 风格的 24dp 矢量图标集，零额外依赖，统一全应用视觉语言。
 */
object KiwiIcons {

    private inline fun materialVector(
        name: String,
        autoMirror: Boolean = false,
        block: PathBuilder.() -> Unit,
    ): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror,
        ).path(
            fill = SolidColor(Color.Black),
            fillAlpha = 1f,
            stroke = null,
            strokeAlpha = 1f,
            strokeLineWidth = 1f,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = StrokeJoin.Bevel,
            strokeLineMiter = 1f,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block,
        ).build()

    /** 服务器机架图标（Dns） */
    val Server: ImageVector by lazy {
        materialVector("Server") {
            // 上层机架框
            moveTo(19f, 15f)
            verticalLineTo(19f)
            horizontalLineTo(5f)
            verticalLineTo(15f)
            horizontalLineTo(19f)
            moveTo(20f, 13f)
            horizontalLineTo(4f)
            curveTo(3.45f, 13f, 3f, 13.45f, 3f, 14f)
            verticalLineTo(20f)
            curveTo(3f, 20.55f, 3.45f, 21f, 4f, 21f)
            horizontalLineTo(20f)
            curveTo(20.55f, 21f, 21f, 20.55f, 21f, 20f)
            verticalLineTo(14f)
            curveTo(21f, 13.45f, 20.55f, 13f, 20f, 13f)
            close()
            moveTo(7f, 18.5f)
            curveTo(6.18f, 18.5f, 5.5f, 17.83f, 5.5f, 17f)
            reflectiveCurveTo(6.18f, 15.5f, 7f, 15.5f)
            reflectiveCurveTo(8.5f, 16.17f, 8.5f, 17f)
            reflectiveCurveTo(7.83f, 18.5f, 7f, 18.5f)
            close()
            // 下层机架框
            moveTo(19f, 5f)
            verticalLineTo(9f)
            horizontalLineTo(5f)
            verticalLineTo(5f)
            horizontalLineTo(19f)
            moveTo(20f, 3f)
            horizontalLineTo(4f)
            curveTo(3.45f, 3f, 3f, 3.45f, 3f, 4f)
            verticalLineTo(10f)
            curveTo(3f, 10.55f, 3.45f, 11f, 4f, 11f)
            horizontalLineTo(20f)
            curveTo(20.55f, 11f, 21f, 10.55f, 21f, 10f)
            verticalLineTo(4f)
            curveTo(21f, 3.45f, 20.55f, 3f, 20f, 3f)
            close()
            moveTo(7f, 8.5f)
            curveTo(6.18f, 8.5f, 5.5f, 7.83f, 5.5f, 7f)
            reflectiveCurveTo(6.18f, 5.5f, 7f, 5.5f)
            reflectiveCurveTo(8.5f, 6.17f, 8.5f, 7f)
            reflectiveCurveTo(7.83f, 8.5f, 7f, 8.5f)
            close()
        }
    }

    /** 开机（PlayArrow 圆角） */
    val Play: ImageVector by lazy {
        materialVector("Play") {
            moveTo(8f, 6.82f)
            verticalLineTo(17.18f)
            curveTo(8f, 17.97f, 8.87f, 18.45f, 9.54f, 18.02f)
            lineTo(17.68f, 12.84f)
            curveTo(18.3f, 12.45f, 18.3f, 11.55f, 17.68f, 11.15f)
            lineTo(9.54f, 5.98f)
            curveTo(8.87f, 5.55f, 8f, 6.03f, 8f, 6.82f)
            close()
        }
    }

    /** 关机（Stop 圆角方块） */
    val Stop: ImageVector by lazy {
        materialVector("Stop") {
            moveTo(8f, 6f)
            horizontalLineTo(16f)
            curveTo(17.1f, 6f, 18f, 6.9f, 18f, 8f)
            verticalLineTo(16f)
            curveTo(18f, 17.1f, 17.1f, 18f, 16f, 18f)
            horizontalLineTo(8f)
            curveTo(6.9f, 18f, 6f, 17.1f, 6f, 16f)
            verticalLineTo(8f)
            curveTo(6f, 6.9f, 6.9f, 6f, 8f, 6f)
            close()
        }
    }

    /** 重启 / 刷新（Refresh） */
    val Refresh: ImageVector by lazy {
        materialVector("Refresh") {
            moveTo(17.65f, 6.35f)
            curveTo(16.2f, 4.9f, 14.21f, 4f, 12f, 4f)
            curveTo(7.58f, 4f, 4.01f, 7.58f, 4.01f, 12f)
            reflectiveCurveTo(7.58f, 20f, 12f, 20f)
            curveTo(15.73f, 20f, 18.84f, 17.45f, 19.73f, 14f)
            horizontalLineTo(17.65f)
            curveTo(16.83f, 16.33f, 14.61f, 18f, 12f, 18f)
            curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f)
            reflectiveCurveTo(8.69f, 6f, 12f, 6f)
            curveTo(13.66f, 6f, 15.14f, 6.69f, 16.22f, 7.78f)
            lineTo(13f, 11f)
            horizontalLineTo(20f)
            verticalLineTo(4f)
            lineTo(17.65f, 6.35f)
            close()
        }
    }

    /** 强制断电（PowerSettingsNew） */
    val PowerOff: ImageVector by lazy {
        materialVector("PowerOff") {
            moveTo(13f, 3f)
            horizontalLineTo(11f)
            verticalLineTo(13f)
            horizontalLineTo(13f)
            verticalLineTo(3f)
            close()
            moveTo(17.83f, 5.17f)
            lineTo(16.41f, 6.59f)
            curveTo(17.99f, 7.86f, 19f, 9.81f, 19f, 12f)
            curveTo(19f, 15.87f, 15.87f, 19f, 12f, 19f)
            reflectiveCurveTo(5f, 15.87f, 5f, 12f)
            curveTo(5f, 9.81f, 6.01f, 7.86f, 7.58f, 6.58f)
            lineTo(6.17f, 5.17f)
            curveTo(4.23f, 6.82f, 3f, 9.26f, 3f, 12f)
            curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
            reflectiveCurveTo(21f, 16.97f, 21f, 12f)
            curveTo(21f, 9.26f, 19.77f, 6.82f, 17.83f, 5.17f)
            close()
        }
    }

    /** 复制（ContentCopy） */
    val Copy: ImageVector by lazy {
        materialVector("Copy") {
            moveTo(16f, 1f)
            horizontalLineTo(4f)
            curveTo(2.9f, 1f, 2f, 1.9f, 2f, 3f)
            verticalLineTo(17f)
            horizontalLineTo(4f)
            verticalLineTo(3f)
            horizontalLineTo(16f)
            verticalLineTo(1f)
            close()
            moveTo(19f, 5f)
            horizontalLineTo(8f)
            curveTo(6.9f, 5f, 6f, 5.9f, 6f, 7f)
            verticalLineTo(21f)
            curveTo(6f, 22.1f, 6.9f, 23f, 8f, 23f)
            horizontalLineTo(19f)
            curveTo(20.1f, 23f, 21f, 22.1f, 21f, 21f)
            verticalLineTo(7f)
            curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f)
            close()
            moveTo(19f, 21f)
            horizontalLineTo(8f)
            verticalLineTo(7f)
            horizontalLineTo(19f)
            verticalLineTo(21f)
            close()
        }
    }

    /** 密钥 / 凭证（VpnKey） */
    val Key: ImageVector by lazy {
        materialVector("Key") {
            moveTo(12.65f, 10f)
            curveTo(11.83f, 7.67f, 9.61f, 6f, 7f, 6f)
            curveTo(3.69f, 6f, 1f, 8.69f, 1f, 12f)
            reflectiveCurveTo(3.69f, 18f, 7f, 18f)
            curveTo(9.61f, 18f, 11.83f, 16.33f, 12.65f, 14f)
            horizontalLineTo(17f)
            verticalLineTo(18f)
            horizontalLineTo(21f)
            verticalLineTo(14f)
            horizontalLineTo(23f)
            verticalLineTo(10f)
            horizontalLineTo(12.65f)
            close()
            moveTo(7f, 14f)
            curveTo(5.9f, 14f, 5f, 13.1f, 5f, 12f)
            reflectiveCurveTo(5.9f, 10f, 7f, 10f)
            reflectiveCurveTo(9f, 10.9f, 9f, 12f)
            reflectiveCurveTo(8.1f, 14f, 7f, 14f)
            close()
        }
    }

    /** 统计图表（ShowChart / Analytics） */
    val Stats: ImageVector by lazy {
        materialVector("Stats") {
            moveTo(19f, 3f)
            horizontalLineTo(5f)
            curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
            verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            verticalLineTo(5f)
            curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
            close()
            moveTo(19f, 19f)
            horizontalLineTo(5f)
            verticalLineTo(5f)
            horizontalLineTo(19f)
            verticalLineTo(19f)
            close()
            moveTo(7f, 12f)
            horizontalLineTo(9f)
            verticalLineTo(17f)
            horizontalLineTo(7f)
            verticalLineTo(12f)
            close()
            moveTo(11f, 7f)
            horizontalLineTo(13f)
            verticalLineTo(17f)
            horizontalLineTo(11f)
            verticalLineTo(7f)
            close()
            moveTo(15f, 10f)
            horizontalLineTo(17f)
            verticalLineTo(17f)
            horizontalLineTo(15f)
            verticalLineTo(10f)
            close()
        }
    }

    /** 网络地球（Language / Public） */
    val Network: ImageVector by lazy {
        materialVector("Network") {
            moveTo(11.99f, 2f)
            curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
            reflectiveCurveTo(6.47f, 22f, 11.99f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
            close()
            moveTo(18.92f, 8f)
            horizontalLineTo(15.97f)
            curveTo(15.65f, 6.75f, 15.19f, 5.55f, 14.59f, 4.44f)
            curveTo(16.43f, 5.07f, 17.96f, 6.35f, 18.92f, 8f)
            close()
            moveTo(12f, 4.04f)
            curveTo(12.83f, 5.24f, 13.48f, 6.57f, 13.91f, 8f)
            horizontalLineTo(10.09f)
            curveTo(10.52f, 6.57f, 11.17f, 5.24f, 12f, 4.04f)
            close()
            moveTo(4.26f, 14f)
            curveTo(4.1f, 13.36f, 4f, 12.69f, 4f, 12f)
            reflectiveCurveTo(4.1f, 10.64f, 4.26f, 10f)
            horizontalLineTo(7.64f)
            curveTo(7.56f, 10.66f, 7.5f, 11.32f, 7.5f, 12f)
            reflectiveCurveTo(7.56f, 13.34f, 7.64f, 14f)
            horizontalLineTo(4.26f)
            close()
            moveTo(5.08f, 16f)
            horizontalLineTo(8.03f)
            curveTo(8.35f, 17.25f, 8.81f, 18.45f, 9.41f, 19.56f)
            curveTo(7.57f, 18.93f, 6.04f, 17.66f, 5.08f, 16f)
            close()
            moveTo(8.03f, 8f)
            horizontalLineTo(5.08f)
            curveTo(6.04f, 6.34f, 7.57f, 5.07f, 9.41f, 4.44f)
            curveTo(8.81f, 5.55f, 8.35f, 6.75f, 8.03f, 8f)
            close()
            moveTo(12f, 19.96f)
            curveTo(11.17f, 18.76f, 10.52f, 17.43f, 10.09f, 16f)
            horizontalLineTo(13.91f)
            curveTo(13.48f, 17.43f, 12.83f, 18.76f, 12f, 19.96f)
            close()
            moveTo(14.34f, 14f)
            horizontalLineTo(9.66f)
            curveTo(9.57f, 13.34f, 9.5f, 12.68f, 9.5f, 12f)
            reflectiveCurveTo(9.57f, 10.65f, 9.66f, 10f)
            horizontalLineTo(14.34f)
            curveTo(14.43f, 10.65f, 14.5f, 11.32f, 14.5f, 12f)
            reflectiveCurveTo(14.43f, 13.34f, 14.34f, 14f)
            close()
            moveTo(14.59f, 19.56f)
            curveTo(15.19f, 18.45f, 15.65f, 17.25f, 15.97f, 16f)
            horizontalLineTo(18.92f)
            curveTo(17.96f, 17.65f, 16.43f, 18.93f, 14.59f, 19.56f)
            close()
            moveTo(16.36f, 14f)
            curveTo(16.44f, 13.34f, 16.5f, 12.68f, 16.5f, 12f)
            reflectiveCurveTo(16.44f, 10.66f, 16.36f, 10f)
            horizontalLineTo(19.74f)
            curveTo(19.9f, 10.64f, 20f, 11.31f, 20f, 12f)
            reflectiveCurveTo(19.9f, 13.36f, 19.74f, 14f)
            horizontalLineTo(16.36f)
            close()
        }
    }

    /** 快照与备份（Backup / Layers） */
    val Snapshots: ImageVector by lazy {
        materialVector("Snapshots") {
            moveTo(11.99f, 18.54f)
            lineTo(4.62f, 12.81f)
            lineTo(3f, 14.07f)
            lineTo(12f, 21.07f)
            lineTo(21f, 14.07f)
            lineTo(19.37f, 12.8f)
            lineTo(11.99f, 18.54f)
            close()
            moveTo(12f, 16f)
            lineTo(19.36f, 10.27f)
            lineTo(21f, 9f)
            lineTo(12f, 2f)
            lineTo(3f, 9f)
            lineTo(4.63f, 10.27f)
            lineTo(12f, 16f)
            close()
            moveTo(12f, 4.53f)
            lineTo(17.74f, 9f)
            lineTo(12f, 13.47f)
            lineTo(6.26f, 9f)
            lineTo(12f, 4.53f)
            close()
        }
    }

    /** 通知（Notifications） */
    val Notifications: ImageVector by lazy {
        materialVector("Notifications") {
            moveTo(12f, 22f)
            curveTo(13.1f, 22f, 14f, 21.1f, 14f, 20f)
            horizontalLineTo(10f)
            curveTo(10f, 21.1f, 10.9f, 22f, 12f, 22f)
            close()
            moveTo(18f, 16f)
            verticalLineTo(11f)
            curveTo(18f, 7.93f, 16.37f, 5.36f, 13.5f, 4.68f)
            verticalLineTo(4f)
            curveTo(13.5f, 3.17f, 12.83f, 2.5f, 12f, 2.5f)
            reflectiveCurveTo(10.5f, 3.17f, 10.5f, 4f)
            verticalLineTo(4.68f)
            curveTo(7.64f, 5.36f, 6f, 7.92f, 6f, 11f)
            verticalLineTo(16f)
            lineTo(4f, 18f)
            verticalLineTo(19f)
            horizontalLineTo(20f)
            verticalLineTo(18f)
            lineTo(18f, 16f)
            close()
            moveTo(16f, 17f)
            horizontalLineTo(8f)
            verticalLineTo(11f)
            curveTo(8f, 8.52f, 9.51f, 6.5f, 12f, 6.5f)
            reflectiveCurveTo(16f, 8.52f, 16f, 11f)
            verticalLineTo(17f)
            close()
        }
    }

    /** 迁移（SwapHoriz） */
    val Migration: ImageVector by lazy {
        materialVector("Migration") {
            moveTo(6.99f, 11f)
            lineTo(3f, 15f)
            lineTo(6.99f, 19f)
            verticalLineTo(16f)
            horizontalLineTo(14f)
            verticalLineTo(14f)
            horizontalLineTo(6.99f)
            verticalLineTo(11f)
            close()
            moveTo(21f, 9f)
            lineTo(17.01f, 5f)
            verticalLineTo(8f)
            horizontalLineTo(10f)
            verticalLineTo(10f)
            horizontalLineTo(17.01f)
            verticalLineTo(13f)
            lineTo(21f, 9f)
            close()
        }
    }

    /** ISO 光盘镜像（Album） */
    val Iso: ImageVector by lazy {
        materialVector("Iso") {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            reflectiveCurveTo(6.48f, 22f, 12f, 22f)
            reflectiveCurveTo(22f, 17.52f, 22f, 12f)
            reflectiveCurveTo(17.52f, 2f, 12f, 2f)
            close()
            moveTo(12f, 20f)
            curveTo(7.59f, 20f, 4f, 16.41f, 4f, 12f)
            reflectiveCurveTo(7.59f, 4f, 12f, 4f)
            reflectiveCurveTo(20f, 7.59f, 20f, 12f)
            reflectiveCurveTo(16.41f, 20f, 12f, 20f)
            close()
            moveTo(12f, 7.5f)
            curveTo(9.51f, 7.5f, 7.5f, 9.51f, 7.5f, 12f)
            reflectiveCurveTo(9.51f, 16.5f, 12f, 16.5f)
            reflectiveCurveTo(16.5f, 14.49f, 16.5f, 12f)
            reflectiveCurveTo(14.49f, 7.5f, 12f, 7.5f)
            close()
            moveTo(12f, 13f)
            curveTo(11.45f, 13f, 11f, 12.55f, 11f, 12f)
            reflectiveCurveTo(11.45f, 11f, 12f, 11f)
            reflectiveCurveTo(13f, 11.45f, 13f, 12f)
            reflectiveCurveTo(12.55f, 13f, 12f, 13f)
            close()
        }
    }

    /** 安全与滥用（Shield） */
    val Shield: ImageVector by lazy {
        materialVector("Shield") {
            moveTo(12f, 2f)
            lineTo(4f, 5f)
            verticalLineTo(11.09f)
            curveTo(4f, 16.14f, 7.41f, 20.85f, 12f, 22f)
            curveTo(16.59f, 20.85f, 20f, 16.14f, 20f, 11.09f)
            verticalLineTo(5f)
            lineTo(12f, 2f)
            close()
            moveTo(18f, 11.09f)
            curveTo(18f, 15.09f, 15.45f, 18.79f, 12f, 19.92f)
            curveTo(8.55f, 18.79f, 6f, 15.1f, 6f, 11.09f)
            verticalLineTo(6.39f)
            lineTo(12f, 4.14f)
            lineTo(18f, 6.39f)
            verticalLineTo(11.09f)
            close()
            moveTo(11f, 7f)
            horizontalLineTo(13f)
            verticalLineTo(13f)
            horizontalLineTo(11f)
            verticalLineTo(7f)
            close()
            moveTo(11f, 15f)
            horizontalLineTo(13f)
            verticalLineTo(17f)
            horizontalLineTo(11f)
            verticalLineTo(15f)
            close()
        }
    }

    /** 重装系统（SystemUpdateAlt） */
    val Reinstall: ImageVector by lazy {
        materialVector("Reinstall") {
            moveTo(12f, 16f)
            lineTo(16f, 12f)
            horizontalLineTo(13f)
            verticalLineTo(3f)
            horizontalLineTo(11f)
            verticalLineTo(12f)
            horizontalLineTo(8f)
            lineTo(12f, 16f)
            close()
            moveTo(21f, 3f)
            horizontalLineTo(15f)
            verticalLineTo(4.99f)
            horizontalLineTo(21f)
            verticalLineTo(19.02f)
            horizontalLineTo(3f)
            verticalLineTo(4.99f)
            horizontalLineTo(9f)
            verticalLineTo(3f)
            horizontalLineTo(3f)
            curveTo(1.9f, 3f, 1f, 3.9f, 1f, 5f)
            verticalLineTo(19f)
            curveTo(1f, 20.1f, 1.9f, 21f, 3f, 21f)
            horizontalLineTo(21f)
            curveTo(22.1f, 21f, 23f, 20.1f, 23f, 19f)
            verticalLineTo(5f)
            curveTo(23f, 3.9f, 22.1f, 3f, 21f, 3f)
            close()
        }
    }

    /** 右箭头（ChevronRight） */
    val ChevronRight: ImageVector by lazy {
        materialVector("ChevronRight", autoMirror = true) {
            moveTo(10f, 6f)
            lineTo(8.59f, 7.41f)
            lineTo(13.17f, 12f)
            lineTo(8.59f, 16.59f)
            lineTo(10f, 18f)
            lineTo(16f, 12f)
            lineTo(10f, 6f)
            close()
        }
    }

    /** 显示密码（Visibility） */
    val Visibility: ImageVector by lazy {
        materialVector("Visibility") {
            moveTo(12f, 4.5f)
            curveTo(7f, 4.5f, 2.73f, 7.61f, 1f, 12f)
            curveTo(2.73f, 16.39f, 7f, 19.5f, 12f, 19.5f)
            reflectiveCurveTo(21.27f, 16.39f, 23f, 12f)
            curveTo(21.27f, 7.61f, 17f, 4.5f, 12f, 4.5f)
            close()
            moveTo(12f, 17f)
            curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f)
            reflectiveCurveTo(9.24f, 7f, 12f, 7f)
            reflectiveCurveTo(17f, 9.24f, 17f, 12f)
            reflectiveCurveTo(14.76f, 17f, 12f, 17f)
            close()
            moveTo(12f, 9f)
            curveTo(10.34f, 9f, 9f, 10.34f, 9f, 12f)
            reflectiveCurveTo(10.34f, 15f, 12f, 15f)
            reflectiveCurveTo(15f, 13.66f, 15f, 12f)
            reflectiveCurveTo(13.66f, 9f, 12f, 9f)
            close()
        }
    }

    /** 隐藏密码（VisibilityOff） */
    val VisibilityOff: ImageVector by lazy {
        materialVector("VisibilityOff") {
            moveTo(12f, 7f)
            curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f)
            curveTo(17f, 12.65f, 16.87f, 13.26f, 16.64f, 13.83f)
            lineTo(19.56f, 16.75f)
            curveTo(21.07f, 15.49f, 22.26f, 13.86f, 22.99f, 12f)
            curveTo(21.26f, 7.61f, 16.99f, 4.5f, 11.99f, 4.5f)
            curveTo(10.59f, 4.5f, 9.25f, 4.75f, 8.01f, 5.2f)
            lineTo(10.17f, 7.36f)
            curveTo(10.74f, 7.13f, 11.35f, 7f, 12f, 7f)
            close()
            moveTo(2f, 4.27f)
            lineTo(4.28f, 6.55f)
            lineTo(4.74f, 7.01f)
            curveTo(3.08f, 8.3f, 1.78f, 10.02f, 1f, 12f)
            curveTo(2.73f, 16.39f, 7f, 19.5f, 12f, 19.5f)
            curveTo(13.55f, 19.5f, 15.03f, 19.2f, 16.38f, 18.66f)
            lineTo(16.8f, 19.08f)
            lineTo(19.73f, 22f)
            lineTo(21f, 20.73f)
            lineTo(3.27f, 3f)
            lineTo(2f, 4.27f)
            close()
            moveTo(7.53f, 9.8f)
            lineTo(9.08f, 11.35f)
            curveTo(9.03f, 11.56f, 9f, 11.78f, 9f, 12f)
            curveTo(9f, 13.66f, 10.34f, 15f, 12f, 15f)
            curveTo(12.22f, 15f, 12.44f, 14.97f, 12.65f, 14.92f)
            lineTo(14.2f, 16.47f)
            curveTo(13.53f, 16.8f, 12.79f, 17f, 12f, 17f)
            curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f)
            curveTo(7f, 11.21f, 7.2f, 10.47f, 7.53f, 9.8f)
            close()
            moveTo(11.84f, 9.02f)
            lineTo(14.99f, 12.17f)
            lineTo(15.01f, 12.01f)
            curveTo(15.01f, 10.35f, 13.67f, 9.01f, 12.01f, 9.01f)
            lineTo(11.84f, 9.02f)
            close()
        }
    }

    /** 置顶图钉（PushPin） */
    val PushPin: ImageVector by lazy {
        materialVector("PushPin") {
            moveTo(16f, 9f)
            verticalLineTo(4f)
            horizontalLineTo(17f)
            curveTo(17.55f, 4f, 18f, 3.55f, 18f, 3f)
            reflectiveCurveTo(17.55f, 2f, 17f, 2f)
            horizontalLineTo(7f)
            curveTo(6.45f, 2f, 6f, 2.45f, 6f, 3f)
            reflectiveCurveTo(6.45f, 4f, 7f, 4f)
            horizontalLineTo(8f)
            verticalLineTo(9f)
            curveTo(8f, 10.66f, 6.66f, 12f, 5f, 12f)
            verticalLineTo(14f)
            horizontalLineTo(10.97f)
            verticalLineTo(21f)
            lineTo(11.97f, 22f)
            lineTo(12.97f, 21f)
            verticalLineTo(14f)
            horizontalLineTo(19f)
            verticalLineTo(12f)
            curveTo(17.34f, 12f, 16f, 10.66f, 16f, 9f)
            close()
        }
    }

    /** 成功勾号（CheckCircle） */
    val CheckCircle: ImageVector by lazy {
        materialVector("CheckCircle") {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            reflectiveCurveTo(6.48f, 22f, 12f, 22f)
            reflectiveCurveTo(22f, 17.52f, 22f, 12f)
            reflectiveCurveTo(17.52f, 2f, 12f, 2f)
            close()
            moveTo(10f, 17f)
            lineTo(5f, 12f)
            lineTo(6.41f, 10.59f)
            lineTo(10f, 14.17f)
            lineTo(17.59f, 6.58f)
            lineTo(19f, 8f)
            lineTo(10f, 17f)
            close()
        }
    }

    /** 警告三角（Warning） */
    val Warning: ImageVector by lazy {
        materialVector("Warning") {
            moveTo(1f, 21f)
            horizontalLineTo(23f)
            lineTo(12f, 2f)
            lineTo(1f, 21f)
            close()
            moveTo(13f, 18f)
            horizontalLineTo(11f)
            verticalLineTo(16f)
            horizontalLineTo(13f)
            verticalLineTo(18f)
            close()
            moveTo(13f, 14f)
            horizontalLineTo(11f)
            verticalLineTo(10f)
            horizontalLineTo(13f)
            verticalLineTo(14f)
            close()
        }
    }

    /** 流量上下行（SwapVert） */
    val Traffic: ImageVector by lazy {
        materialVector("Traffic") {
            moveTo(16f, 17.01f)
            verticalLineTo(10f)
            horizontalLineTo(14f)
            verticalLineTo(17.01f)
            horizontalLineTo(11f)
            lineTo(15f, 21f)
            lineTo(19f, 17.01f)
            horizontalLineTo(16f)
            close()
            moveTo(9f, 3f)
            lineTo(5f, 6.99f)
            horizontalLineTo(8f)
            verticalLineTo(14f)
            horizontalLineTo(10f)
            verticalLineTo(6.99f)
            horizontalLineTo(13f)
            lineTo(9f, 3f)
            close()
        }
    }

    /** 芯片 / 内存（Memory） */
    val Memory: ImageVector by lazy {
        materialVector("Memory") {
            moveTo(15f, 9f)
            horizontalLineTo(9f)
            verticalLineTo(15f)
            horizontalLineTo(15f)
            verticalLineTo(9f)
            close()
            moveTo(13f, 13f)
            horizontalLineTo(11f)
            verticalLineTo(11f)
            horizontalLineTo(13f)
            verticalLineTo(13f)
            close()
            moveTo(21f, 11f)
            verticalLineTo(9f)
            horizontalLineTo(19f)
            verticalLineTo(7f)
            curveTo(19f, 5.9f, 18.1f, 5f, 17f, 5f)
            horizontalLineTo(15f)
            verticalLineTo(3f)
            horizontalLineTo(13f)
            verticalLineTo(5f)
            horizontalLineTo(11f)
            verticalLineTo(3f)
            horizontalLineTo(9f)
            verticalLineTo(5f)
            horizontalLineTo(7f)
            curveTo(5.9f, 5f, 5f, 5.9f, 5f, 7f)
            verticalLineTo(9f)
            horizontalLineTo(3f)
            verticalLineTo(11f)
            horizontalLineTo(5f)
            verticalLineTo(13f)
            horizontalLineTo(3f)
            verticalLineTo(15f)
            horizontalLineTo(5f)
            verticalLineTo(17f)
            curveTo(5f, 18.1f, 5.9f, 19f, 7f, 19f)
            horizontalLineTo(9f)
            verticalLineTo(21f)
            horizontalLineTo(11f)
            verticalLineTo(19f)
            horizontalLineTo(13f)
            verticalLineTo(21f)
            horizontalLineTo(15f)
            verticalLineTo(19f)
            horizontalLineTo(17f)
            curveTo(18.1f, 19f, 19f, 18.1f, 19f, 17f)
            verticalLineTo(15f)
            horizontalLineTo(21f)
            verticalLineTo(13f)
            horizontalLineTo(19f)
            verticalLineTo(11f)
            horizontalLineTo(21f)
            close()
            moveTo(17f, 17f)
            horizontalLineTo(7f)
            verticalLineTo(7f)
            horizontalLineTo(17f)
            verticalLineTo(17f)
            close()
        }
    }

    /** 磁盘存储（Storage） */
    val Storage: ImageVector by lazy {
        materialVector("Storage") {
            moveTo(2f, 20f)
            horizontalLineTo(22f)
            verticalLineTo(16f)
            horizontalLineTo(2f)
            verticalLineTo(20f)
            close()
            moveTo(4f, 17f)
            horizontalLineTo(6f)
            verticalLineTo(19f)
            horizontalLineTo(4f)
            verticalLineTo(17f)
            close()
            moveTo(2f, 4f)
            verticalLineTo(8f)
            horizontalLineTo(22f)
            verticalLineTo(4f)
            horizontalLineTo(2f)
            close()
            moveTo(6f, 7f)
            horizontalLineTo(4f)
            verticalLineTo(5f)
            horizontalLineTo(6f)
            verticalLineTo(7f)
            close()
            moveTo(2f, 14f)
            horizontalLineTo(22f)
            verticalLineTo(10f)
            horizontalLineTo(2f)
            verticalLineTo(14f)
            close()
            moveTo(4f, 11f)
            horizontalLineTo(6f)
            verticalLineTo(13f)
            horizontalLineTo(4f)
            verticalLineTo(11f)
            close()
        }
    }

    /** 终端（Terminal） */
    val Terminal: ImageVector by lazy {
        materialVector("Terminal") {
            moveTo(20f, 4f)
            horizontalLineTo(4f)
            curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f)
            verticalLineTo(18f)
            curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
            horizontalLineTo(20f)
            curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
            verticalLineTo(6f)
            curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f)
            close()
            moveTo(20f, 18f)
            horizontalLineTo(4f)
            verticalLineTo(8f)
            horizontalLineTo(20f)
            verticalLineTo(18f)
            close()
            moveTo(18f, 17f)
            horizontalLineTo(12f)
            verticalLineTo(15f)
            horizontalLineTo(18f)
            verticalLineTo(17f)
            close()
            moveTo(7.5f, 17f)
            lineTo(6.09f, 15.59f)
            lineTo(8.67f, 13f)
            lineTo(6.08f, 10.41f)
            lineTo(7.5f, 9f)
            lineTo(11.5f, 13f)
            lineTo(7.5f, 17f)
            close()
        }
    }

    /** 位置（Place） */
    val Location: ImageVector by lazy {
        materialVector("Location") {
            moveTo(12f, 2f)
            curveTo(8.13f, 2f, 5f, 5.13f, 5f, 9f)
            curveTo(5f, 14.25f, 12f, 22f, 12f, 22f)
            reflectiveCurveTo(19f, 14.25f, 19f, 9f)
            curveTo(19f, 5.13f, 15.87f, 2f, 12f, 2f)
            close()
            moveTo(12f, 11.5f)
            curveTo(10.62f, 11.5f, 9.5f, 10.38f, 9.5f, 9f)
            reflectiveCurveTo(10.62f, 6.5f, 12f, 6.5f)
            reflectiveCurveTo(14.5f, 7.62f, 14.5f, 9f)
            reflectiveCurveTo(13.38f, 11.5f, 12f, 11.5f)
            close()
        }
    }
}
