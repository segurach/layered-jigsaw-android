package com.layeredjigsaw.app.domain.model

fun interface AlphaMask {
    fun opaqueRatio(layer: LayerId, col: Int, row: Int, gridSize: Int): Float
}

object FullOpaqueAlphaMask : AlphaMask {
    override fun opaqueRatio(layer: LayerId, col: Int, row: Int, gridSize: Int): Float = 1f
}
