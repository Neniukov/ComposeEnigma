package com.neniukov.composeenigma.ui.floorplan

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.neniukov.composeenigma.ui.theme.FloorplanColors as C

internal class FloorplanArtwork {
    private val face = Path()

    fun DrawScope.draw(tilt: Float, floorColor: (FloorplanRoom) -> Color) {
        drawRect(Brush.radialGradient(listOf(C.StageLight, C.Stage), radius = size.maxDimension * .65f))
        val gridStep = size.width / 17f
        for (index in 1..16) {
            val x = gridStep * index
            drawLine(C.Grid, Offset(x, 0f), Offset(x, size.height), .5.dp.toPx())
        }
        var y = gridStep
        while (y < size.height) {
            drawLine(C.Grid, Offset(0f, y), Offset(size.width, y), .5.dp.toPx())
            y += gridStep
        }
        with(Scene(this, FloorplanProjection(size, tilt), tilt)) {
            plate(-.38f, -.16f, 10.42f, 8.52f, -.70f * tilt, C.Shadow.copy(alpha = tilt * .44f))
            plate(-.24f, -.20f, 10.24f, 8.24f, -.54f * tilt, C.Shadow)
            block(-.18f, -.18f, 10.18f, 8.18f, 0f, C.Slab, base = -.36f)

            for (room in FloorplanRoom.entries) {
                val bounds = room.bounds
                plate(bounds.left, bounds.top, bounds.right, bounds.bottom, 0f, floorColor(room))
                drawFloorLines(room)
            }

            // Rear walls rise above the model. The near walls stay low to expose the interior.
            block(0f, 0f, 10f, .18f, 1.58f, C.Wall)
            block(0f, .18f, .18f, 8f, 1.44f, C.Wall)
            block(1f, .045f, 4.8f, .21f, 1.12f, C.Window, base = .37f)
            block(6.7f, .045f, 9.25f, .21f, 1.12f, C.Window, base = .37f)
            for (x in listOf(1f, 2.9f, 4.8f, 6.7f, 7.975f, 9.25f)) {
                block(x - .04f, .04f, x + .04f, .22f, 1.18f, C.Wall, base = .31f)
            }

            drawLiving()
            block(5.7f, .18f, 5.9f, 3.25f, .49f, C.Wall)
            block(5.7f, 4.26f, 5.9f, 6.01f, .49f, C.Wall)
            block(5.7f, 7.04f, 5.9f, 7.82f, .49f, C.Wall)
            drawBedroom()
            block(5.9f, 4.71f, 9.83f, 4.89f, .51f, C.Wall)
            drawBath()

            block(9.82f, .18f, 10f, 8f, .36f, C.Wall)
            block(.18f, 7.82f, 3.86f, 8f, .36f, C.Wall)
            block(5.14f, 7.82f, 9.82f, 8f, .36f, C.Wall)
        }
    }

    private inner class Scene(
        private val scope: DrawScope,
        private val projection: FloorplanProjection,
        private val tilt: Float,
    ) {
        fun drawFloorLines(room: FloorplanRoom) {
            val r = room.bounds
            val ink = C.Outline.copy(alpha = .20f)
            var y = r.top + .38f
            while (y < r.bottom) {
                line(r.left, y, r.right, y, ink)
                y += if (room == FloorplanRoom.Bath) .55f else .38f
            }
            if (room == FloorplanRoom.Bath) {
                var x = r.left + .55f
                while (x < r.right) {
                    line(x, r.top, x, r.bottom, ink)
                    x += .55f
                }
            }
        }

        fun drawLiving() {
            block(.28f, 4.94f, .96f, 7.48f, .80f, C.Wood)
            block(.25f, 4.90f, 1.01f, 7.53f, .89f, C.Linen, base = .80f)
            plate(.38f, 5.18f, .85f, 5.80f, .89f * tilt, C.Tile)
            plate(.38f, 6.59f, .85f, 7.09f, .89f * tilt, C.Outline)

            plate(1.05f, 1.12f, 4.86f, 4.18f, .014f, C.Rug)
            for (index in 1..6) {
                val y = 1.12f + index * .43f
                line(1.14f, y, 4.78f, y, C.Wall)
            }
            block(1.16f, 1.13f, 4.22f, 2.20f, .46f, C.Upholstery)
            block(1.16f, 1.13f, 4.22f, 1.39f, .81f, C.Upholstery, base = .40f)
            block(1.16f, 1.39f, 1.42f, 2.20f, .67f, C.Upholstery, base = .46f)
            block(3.96f, 1.39f, 4.22f, 2.20f, .67f, C.Upholstery, base = .46f)
            block(1.55f, 1.50f, 2.12f, 1.97f, .54f, C.Linen, base = .46f)
            block(3.30f, 1.51f, 3.81f, 1.96f, .54f, C.Wood, base = .46f)
            block(2.26f, 2.80f, 3.66f, 3.49f, .43f, C.Wood)
            plate(2.53f, 2.91f, 2.88f, 3.16f, .435f * tilt, C.Linen)
            drawPlant(4.83f, .87f)

            block(2.46f, 5.20f, 3.02f, 5.73f, .36f, C.Upholstery)
            block(3.55f, 5.20f, 4.11f, 5.73f, .36f, C.Upholstery)
            block(2.40f, 5.62f, 4.17f, 6.50f, .62f, C.Wood)
            block(2.46f, 6.43f, 3.02f, 6.96f, .36f, C.Upholstery)
            block(3.55f, 6.43f, 4.11f, 6.96f, .36f, C.Upholstery)
        }

        fun drawBedroom() {
            plate(6.45f, .85f, 9.42f, 4.02f, .014f, C.Rug)
            block(6.12f, 1.06f, 6.67f, 1.63f, .53f, C.Wood)
            block(9.13f, 1.06f, 9.68f, 1.63f, .53f, C.Wood)
            block(6.80f, 1.05f, 8.99f, 3.78f, .35f, C.Wood)
            block(6.80f, 1.05f, 8.99f, 1.23f, .84f, C.Wood, base = .35f)
            block(6.88f, 1.24f, 8.91f, 3.70f, .54f, C.Linen, base = .35f)
            block(7.03f, 1.36f, 7.82f, 1.92f, .63f, C.Linen, base = .54f)
            block(7.98f, 1.36f, 8.77f, 1.92f, .63f, C.Linen, base = .54f)
            block(6.88f, 2.07f, 8.91f, 3.67f, .59f, C.Upholstery, base = .54f)
            plate(6.88f, 3.19f, 8.91f, 3.35f, .595f * tilt, C.Foliage)
        }

        fun drawBath() {
            plate(7.60f, 6.12f, 8.43f, 7.32f, .012f, C.Rug)
            block(8.68f, 5.07f, 9.62f, 7.37f, .53f, C.Linen)
            plate(8.82f, 5.26f, 9.48f, 7.18f, .54f * tilt, C.Window)
            block(6.13f, 5.15f, 7.40f, 5.77f, .62f, C.Wood)
            block(6.15f, 5.13f, 7.45f, 5.80f, .70f, C.Linen, base = .62f)
            plate(6.48f, 5.28f, 7.08f, 5.61f, .71f * tilt, C.Tile)
            drawPlant(6.42f, 7.33f)
        }

        private fun drawPlant(x: Float, y: Float) {
            block(x - .18f, y - .18f, x + .18f, y + .18f, .25f, C.Wood)
            val canopy = projection.project(x, y, .49f * tilt)
            val radius = (projection.project(x + .25f, y) - projection.project(x, y)).getDistance()
            scope.drawCircle(C.Foliage, radius, canopy)
            scope.drawCircle(C.Tile, radius * .51f, canopy - Offset(radius * .23f, radius * .21f))
        }

        fun block(
            left: Float,
            top: Float,
            right: Float,
            bottom: Float,
            height: Float,
            color: Color,
            base: Float = 0f,
        ) {
            val z = height * tilt
            val ground = base * tilt
            val a = projection.project(left, top, z)
            val b = projection.project(right, top, z)
            val c = projection.project(right, bottom, z)
            val d = projection.project(left, bottom, z)
            if (tilt > 0f) {
                quad(b, c, projection.project(right, bottom, ground), projection.project(right, top, ground), lerp(color, C.Outline, .35f))
                quad(d, c, projection.project(right, bottom, ground), projection.project(left, bottom, ground), lerp(color, C.Outline, .20f))
            }
            quad(a, b, c, d, color)
            scope.drawPath(face, C.Outline.copy(alpha = .47f), style = Stroke(scope.density * .65f))
        }

        fun plate(left: Float, top: Float, right: Float, bottom: Float, z: Float, color: Color) {
            quad(
                projection.project(left, top, z),
                projection.project(right, top, z),
                projection.project(right, bottom, z),
                projection.project(left, bottom, z),
                color,
            )
        }

        private fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color) {
            scope.drawLine(color, projection.project(x1, y1), projection.project(x2, y2), scope.density * .55f)
        }

        private fun quad(a: Offset, b: Offset, c: Offset, d: Offset, color: Color) {
            face.rewind()
            face.moveTo(a.x, a.y)
            face.lineTo(b.x, b.y)
            face.lineTo(c.x, c.y)
            face.lineTo(d.x, d.y)
            face.close()
            scope.drawPath(face, color)
        }
    }
}
