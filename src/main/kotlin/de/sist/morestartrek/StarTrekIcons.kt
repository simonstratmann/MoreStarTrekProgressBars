package de.sist.morestartrek

import com.intellij.openapi.util.IconLoader

object StarTrekIcons {
    @JvmField
    val ENTERPRISE_ICON = IconLoader.getIcon("/uss-enterprise-toright.png", StarTrekIcons::class.java)

    @JvmField
    val ENTERPRISE_REVERSED_ICON = IconLoader.getIcon("/uss-enterprise-toleft.png", StarTrekIcons::class.java)

    @JvmField
    val VOYAGER_ICON = IconLoader.getIcon("/uss-voyager-toright.png", StarTrekIcons::class.java)

    @JvmField
    val VOYAGER_REVERSED_ICON = IconLoader.getIcon("/uss-voyager-toleft.png", StarTrekIcons::class.java)

    @JvmField
    val DEFIANT_ICON = IconLoader.getIcon("/uss-defiant-toright.png", StarTrekIcons::class.java)

    @JvmField
    val DEFIANT_REVERSED_ICON = IconLoader.getIcon("/uss-defiant-toleft.png", StarTrekIcons::class.java)
}
