package com.uom.vvdmc.dr.security

import com.uom.vvdmc.dr.BuildConfig

object FlavorRolePolicy {
    const val ALLOW_ADMIN_ACCESS: Boolean = false
    val FLAVOR_NAME: String = BuildConfig.APP_ROLE_FLAVOR
}
