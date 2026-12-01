package com.neniukov.composeenigma.ui.alba

import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.vector.PathParser
import com.neniukov.composeenigma.R

internal enum class AlbaShot(
    val view: AlbaView,
    @param:DrawableRes private val boucle: Int,
    @param:DrawableRes private val linen: Int,
    @param:DrawableRes private val velvet: Int,
) {
    Front(AlbaView.Chair, R.drawable.alba_oat, R.drawable.alba_linen, R.drawable.alba_velvet),
    Turn(AlbaView.Chair, R.drawable.alba_oat_turn, R.drawable.alba_linen_turn, R.drawable.alba_velvet_turn),
    Profile(AlbaView.Chair, R.drawable.alba_oat_profile, R.drawable.alba_linen_profile, R.drawable.alba_velvet_profile),
    Compact(AlbaView.Room, R.drawable.alba_oat_compact_room, R.drawable.alba_linen_compact_room, R.drawable.alba_velvet_compact_room),
    Standard(AlbaView.Room, R.drawable.alba_oat_room, R.drawable.alba_linen_room, R.drawable.alba_velvet_room),
    Grand(AlbaView.Room, R.drawable.alba_oat_grand_room, R.drawable.alba_linen_grand_room, R.drawable.alba_velvet_grand_room);

    @DrawableRes
    fun photo(material: AlbaMaterial): Int = when (material) {
        AlbaMaterial.Boucle -> boucle
        AlbaMaterial.Linen -> linen
        AlbaMaterial.Velvet -> velvet
    }

    companion object {
        val angles = listOf(Front, Turn, Profile)
        val sizes = listOf(Compact, Standard, Grand)
    }
}

internal data class AlbaShotMask(val fabric: Path, val chair: Path)

internal fun AlbaShot.mask(material: AlbaMaterial): AlbaShotMask {
    val fabric = when (this) {
        AlbaShot.Front, AlbaShot.Standard -> upholsteryPath(view)
        AlbaShot.Compact -> if (material == AlbaMaterial.Linen) {
            svg(
                "M 123 466 C 101 451 89 398 86 319 C 80 264 102 227 145 211 " +
                    "C 214 184 297 206 349 231 C 407 249 449 270 456 322 " +
                    "C 466 373 448 443 431 459 C 381 472 306 481 235 482 C 185 482 148 479 123 466 Z",
            )
        } else {
            svg(
                "M 122 468 C 98 453 86 400 85 305 C 81 250 106 219 150 209 " +
                    "C 217 193 297 221 347 242 C 418 258 453 283 455 345 " +
                    "C 460 391 444 445 424 461 C 374 476 307 483 233 486 C 184 486 145 480 122 468 Z",
            )
        }
        AlbaShot.Grand -> svg(
            "M 90 466 C 60 442 50 382 48 296 C 47 242 67 204 109 191 " +
                "C 181 165 270 182 345 196 C 432 213 492 242 510 299 " +
                "C 530 359 510 436 484 457 C 432 475 320 488 211 488 C 157 486 116 480 90 466 Z",
        )
        AlbaShot.Turn -> svg(
            "M 140 473 C 106 451 81 370 79 292 C 74 242 99 190 147 169 " +
                "C 206 142 291 166 354 189 C 415 211 464 216 502 240 " +
                "C 544 265 551 313 547 368 C 545 416 538 447 515 463 C 444 483 344 496 255 491 " +
                "C 202 491 164 485 140 473 Z",
        )
        AlbaShot.Profile -> if (material == AlbaMaterial.Velvet) {
            svg(
                "M 133 473 C 108 454 80 383 75 303 C 69 243 80 194 107 174 " +
                    "C 135 150 185 175 232 199 C 290 228 329 234 372 255 " +
                    "C 403 268 417 284 430 298 C 484 301 521 322 532 358 " +
                    "C 543 395 532 456 506 473 C 473 489 389 488 287 488 C 218 489 156 488 133 473 Z",
            )
        } else {
            svg(
                "M 140 473 C 116 458 88 399 82 320 C 75 261 89 194 115 171 " +
                    "C 139 147 180 163 227 185 C 281 212 324 234 383 252 " +
                    "C 447 270 505 275 530 318 C 554 354 551 432 518 466 C 485 486 399 486 309 487 " +
                    "C 230 487 161 486 140 473 Z",
            )
        }
    }
    val wood = when (this) {
        AlbaShot.Front -> "M 114 460 L 515 455 L 513 480 C 509 495 399 504 292 514 C 221 522 162 514 125 500 Q 111 493 114 460 Z"
        AlbaShot.Standard -> "M 104 458 L 467 450 L 464 481 C 453 493 308 511 210 511 C 163 510 120 505 105 489 Z"
        AlbaShot.Compact -> "M 124 462 L 425 455 L 424 480 C 414 493 302 507 230 508 C 186 508 140 504 126 490 Z"
        AlbaShot.Grand -> "M 90 460 L 484 451 L 483 478 C 474 493 325 511 218 511 C 166 511 111 505 94 491 Z"
        AlbaShot.Turn -> "M 140 468 L 515 457 L 516 482 C 511 497 381 514 284 518 C 231 518 164 515 145 500 Z"
        AlbaShot.Profile -> if (material == AlbaMaterial.Velvet) {
            "M 133 468 L 507 468 L 506 494 C 498 512 389 516 290 516 C 215 516 149 510 134 493 Z"
        } else {
            "M 140 465 L 518 460 L 517 491 C 509 512 392 514 293 514 C 220 516 153 511 144 496 Z"
        }
    }
    val base = svg(wood)
    val fit = when (material) {
        AlbaMaterial.Boucle -> null
        AlbaMaterial.Linen -> when (this) {
            AlbaShot.Grand -> Rect(-3f, -7f, 10f, 0f)
            AlbaShot.Turn -> Rect(7f, -2f, -18f, -2f)
            AlbaShot.Profile -> Rect(1f, -3f, -7f, -6f)
            else -> null
        }
        AlbaMaterial.Velvet -> when (this) {
            AlbaShot.Compact -> Rect(1f, -8f, -4f, -6f)
            AlbaShot.Grand -> Rect(-8f, -10f, 20f, -1f)
            AlbaShot.Turn -> Rect(-4f, -1f, -3f, 0f)
            else -> null
        }
    }
    if (fit != null) {
        val bounds = fabric.getBounds()
        val scaleX = (bounds.width + fit.right - fit.left) / bounds.width
        val scaleY = (bounds.height + fit.bottom - fit.top) / bounds.height
        val transform = Matrix().apply {
            translate(bounds.left + fit.left, bounds.top + fit.top)
            scale(scaleX, scaleY)
            translate(-bounds.left, -bounds.top)
        }
        fabric.transform(transform)
        base.transform(transform)
    }
    return AlbaShotMask(fabric, Path.combine(PathOperation.Union, fabric, base))
}

private fun svg(path: String): Path = PathParser().parsePathString(path).toPath()
