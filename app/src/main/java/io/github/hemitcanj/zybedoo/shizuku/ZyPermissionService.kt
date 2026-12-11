package io.github.hemitcanj.zybedoo.shizuku

import android.os.Binder
import android.os.IBinder
import android.os.Parcel

/**
 * 内置服务端「管理器」回调服务（策略 3 使用）。
 *
 * 服务端经 `--class` 实例化本类并调用 onBind() 获取 Binder，
 * 用于接收其他应用的权限确认回调（confirmPermission / onRequestPermission 等事务）。
 * 事务码未知（服务端已混淆），故对任意事务回复「无异常」，
 * 服务端据此认为管理器已确认；具体授权由本应用弹窗 + 权限文件写入完成。
 * 即使协议不匹配导致服务端报错，也仅影响服务端进程，不影响本应用。
 */
class ZyPermissionService {

    fun onBind(): IBinder = object : Binder() {
        override fun onTransact(
            code: Int,
            data: Parcel,
            reply: Parcel?,
            flags: Int
        ): Boolean {
            try {
                reply?.writeNoException()
            } catch (_: Exception) {
                // ignore
            }
            return true
        }
    }
}
