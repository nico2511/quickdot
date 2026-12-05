/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

/**
 * Masque la barre d'état pendant que l'île est active, sans décaler la toolbar.
 */
internal interface CameraPillStatusBarHost {
    fun onIslandActive()
    fun onIslandIdle(immediate: Boolean)
    fun onCollapseAnimationFinished()
    fun forceShowForLifecycle()
}