package com.neniukov.composeenigma.ui.apartment

import kotlin.math.sin

internal object ApartmentFinishes {
    val plaster = Finish(0xDCD1BD, Surface.Plaster)
    val ceiling = Finish(0xF0EBDF, Surface.Plaster)
    val hallPlaster = Finish(0xB9AA93, Surface.Plaster)
    val limewash = Finish(0xB5B7A0, Surface.Plaster)
    val oak = Finish(0xC69461, Surface.OakFloor)
    val walnut = Finish(0x835231, Surface.Walnut)
    val door = Finish(0x785439, Surface.Walnut)
    val cream = Finish(0xE2D4BC, Surface.Linen)
    val bone = Finish(0xEAE1CA, Surface.Stone)
    val sand = Finish(0xB9A285, Surface.Linen)
    val rust = Finish(0xBC643C, Surface.Linen)
    val olive = Finish(0x6D7655, Surface.Linen)
    val slate = Finish(0x454B42, Surface.Stone)
    val dark = Finish(0x343633, Surface.Metal)
    val brass = Finish(0xBE9062, Surface.Metal)
    val concrete = Finish(0xB0AAA0, Surface.Stone)
    val warmLight = Finish(0xFFE2B3, Surface.Glow)
    val glass = Finish(0xC4E4E6, Surface.Glass)
    val blackGlass = Finish(0x393E3E, Surface.Screen)
    val leaf = Finish(0x65804D, Surface.Leaf)
    val youngLeaf = Finish(0x7F955C, Surface.Leaf)
    val terracotta = Finish(0xA86C50, Surface.Stone)
}

internal class ApartmentScene {
    val building = ApartmentMesh().apply {
        entryAndHall()
        livingShell()
        balcony()
        furnishLiving()
    }
    val entranceLeaf = ApartmentMesh().apply { entranceDoor() }
    val glazedLeaf = ApartmentMesh().apply { balconyDoor() }
    val fixedGlass = ApartmentMesh().apply {
        for ((left, right) in listOf(-1.29f to .10f, .15f to 1.63f, 1.69f to 2.96f)) {
            pane(left, right, 9.05f)
        }
    }
    val movingGlass = ApartmentMesh().apply { pane(-2.70f, -1.39f, 9.01f) }
    val exterior = ApartmentMesh().apply { exterior() }
}

private fun ApartmentMesh.entryAndHall() = with(ApartmentFinishes) {
    box(-1.48f, -.2f, -2.84f, 1.48f, 0f, 0f, concrete)
    box(-1.29f, -.16f, -.018f, 1.29f, 0f, 3.47f, oak)
    box(-1.52f, 0f, -2.86f, -1.31f, 2.68f, .12f, hallPlaster)
    box(1.31f, 0f, -2.86f, 1.52f, 2.68f, .12f, hallPlaster)
    box(-1.52f, 0f, -2.86f, 1.52f, 2.68f, -2.69f, hallPlaster)
    box(-1.49f, 0f, -.14f, -.60f, 2.70f, .14f, hallPlaster)
    box(.60f, 0f, -.14f, 1.49f, 2.70f, .14f, hallPlaster)
    box(-.61f, 2.34f, -.14f, .61f, 2.70f, .14f, hallPlaster)
    box(-.66f, 0f, -.17f, -.585f, 2.40f, .15f, walnut, .009f)
    box(.585f, 0f, -.17f, .66f, 2.40f, .15f, walnut, .009f)
    box(-.66f, 2.31f, -.17f, .66f, 2.40f, .15f, walnut, .009f)
    box(-.59f, .003f, -.13f, .59f, .027f, .13f, brass, .005f)
    box(-1.48f, 2.65f, -2.85f, 1.48f, 2.80f, -.02f, ceiling)

    box(-1.30f, 0f, .14f, -1.12f, 2.72f, 3.48f, plaster)
    box(1.12f, 0f, .14f, 1.30f, 2.72f, 3.48f, plaster)
    box(-1.29f, 2.64f, .1f, 1.29f, 2.84f, 3.54f, ceiling)
    box(-1.12f, .005f, .15f, -1.095f, .108f, 3.40f, ceiling, .004f)
    box(1.095f, .005f, .15f, 1.12f, .108f, 3.40f, ceiling, .004f)

    box(-.51f, .004f, -1.13f, .51f, .022f, -.30f, Finish(0x76614C, Surface.Linen), .009f)
    box(-.573f, 1.63f, -.177f, -.533f, 1.79f, -.153f, brass, .006f)
    box(-.531f, 1.63f, -.178f, -.497f, 1.79f, -.153f, dark, .004f)
    soffitLight(0f, 2.64f, -1.20f)
    soffitLight(0f, 2.62f, .76f)
    soffitLight(0f, 2.62f, 2.75f)

    box(-1.12f, .13f, .76f, -.78f, .84f, 2.34f, walnut, .024f)
    box(-1.13f, .84f, .74f, -.76f, .885f, 2.36f, bone, .016f)
    for (z in 0..2) {
        val from = .80f + z * .50f
        box(-.794f, .21f, from, -.765f, .80f, from + .48f, walnut, .008f)
        box(-.762f, .68f, from + .18f, -.72f, .702f, from + .30f, brass, .005f)
    }
    tube(Vec3(-.94f, .88f, 1.94f), Vec3(-.94f, 1.115f, 1.94f), .093f, .06f, terracotta)
    box(-1.116f, 1.09f, .91f, -1.068f, 2.32f, 1.74f, dark, .023f)
    box(-1.067f, 1.13f, .95f, -1.058f, 2.28f, 1.70f, Finish(0xCABCAE, Surface.Screen), .003f)
    box(1.083f, 1.25f, .77f, 1.119f, 2.06f, 1.39f, walnut, .012f)
    box(1.077f, 1.286f, .806f, 1.085f, 2.024f, 1.354f, Finish(0xD3B999, Surface.Art))
    box(1.083f, 1.25f, 1.56f, 1.119f, 2.06f, 2.18f, walnut, .012f)
    box(1.077f, 1.286f, 1.596f, 1.085f, 2.024f, 2.144f, Finish(0xAD9C7A, Surface.Art))
    box(-.48f, .001f, .48f, .48f, .013f, 3.09f, Finish(0x9D7861, Surface.Linen), .005f)
}

private fun ApartmentMesh.entranceDoor() = with(ApartmentFinishes) {
    box(-1.155f, .034f, -.049f, -.013f, 2.306f, .031f, door, .015f)
    for (x in 0..11) {
        val start = -1.13f + x * .043f
        box(start, .062f, -.063f, start + .023f, 2.279f, -.047f, walnut, .005f)
    }
    box(-1.05f, .81f, -.077f, -.995f, 1.18f, -.048f, dark, .014f)
    tube(Vec3(-1.021f, 1.05f, -.071f), Vec3(-1.021f, 1.05f, -.137f), .024f, .024f, brass)
    tube(Vec3(-1.038f, 1.05f, -.137f), Vec3(-.875f, 1.05f, -.137f), .019f, .019f, brass)
    tube(Vec3(-1.021f, 1.05f, .025f), Vec3(-1.021f, 1.05f, .104f), .024f, .024f, brass)
    tube(Vec3(-1.035f, 1.05f, .104f), Vec3(-.875f, 1.05f, .104f), .019f, .019f, brass)
    tube(Vec3(-.57f, 1.56f, -.053f), Vec3(-.57f, 1.56f, -.073f), .019f, .019f, brass)
    tube(Vec3(-.57f, 1.56f, -.072f), Vec3(-.57f, 1.56f, -.076f), .010f, .010f, dark)
}

private fun ApartmentMesh.livingShell() = with(ApartmentFinishes) {
    box(-3.52f, -.17f, 3.41f, 3.56f, 0f, 9.10f, oak)
    box(-3.52f, 0f, 3.40f, -3.34f, 2.86f, 9.15f, limewash)
    box(3.38f, 0f, 3.40f, 3.56f, 2.86f, 9.15f, plaster)
    box(-3.51f, 0f, 3.24f, -1.11f, 2.86f, 3.42f, plaster)
    box(1.11f, 0f, 3.24f, 3.55f, 2.86f, 3.42f, plaster)
    box(-1.12f, 2.50f, 3.36f, 1.12f, 2.85f, 3.53f, ceiling)
    box(-3.53f, 2.81f, 3.41f, 3.56f, 2.98f, 9.15f, ceiling)
    box(-3.34f, .005f, 3.43f, -3.30f, .095f, 9.02f, limewash, .004f)
    box(3.34f, .005f, 3.43f, 3.38f, .095f, 9.02f, ceiling, .004f)
    box(-3.31f, .005f, 3.42f, -1.15f, .095f, 3.45f, ceiling, .004f)
    box(1.15f, .005f, 3.42f, 3.37f, .095f, 3.45f, ceiling, .004f)

    box(-3.55f, 0f, 8.98f, -2.76f, 2.82f, 9.19f, plaster)
    box(2.98f, 0f, 8.98f, 3.57f, 2.82f, 9.19f, plaster)
    box(-2.77f, 2.55f, 8.98f, 2.99f, 2.82f, 9.19f, plaster)
    box(-2.76f, .002f, 8.97f, 2.99f, .068f, 9.15f, dark, .009f)
    box(-2.76f, 2.48f, 8.99f, 2.99f, 2.558f, 9.14f, dark, .012f)
    for (x in listOf(-2.77f, -1.325f, .124f, 1.657f, 2.98f)) {
        box(x - .029f, .048f, 9.008f, x + .029f, 2.50f, 9.118f, dark, .008f)
    }
    box(-1.292f, .072f, 9.015f, 2.95f, .11f, 9.13f, dark, .005f)
    box(-3.18f, 2.68f, 8.78f, 3.17f, 2.72f, 8.82f, brass, .01f)
    curtain(-3.25f, -2.84f)
    curtain(2.45f, 3.26f)
    soffitLight(-2.49f, 2.80f, 4.48f)
    soffitLight(2.48f, 2.80f, 4.48f)
}

private fun ApartmentMesh.curtain(left: Float, right: Float) = with(ApartmentFinishes) {
    fun sample(i: Int, bottom: Boolean): Vec3 {
        val t = i / 44f
        val wave = sin(t * 46f)
        return Vec3(
            blend(left, right, t) + if (bottom) .015f * wave else 0f,
            if (bottom) .047f + .014f * wave else 2.675f,
            8.77f + .048f * wave,
        )
    }
    for (i in 0 until 44) {
        val a = sample(i, false)
        val b = sample(i + 1, false)
        val c = sample(i + 1, true)
        val d = sample(i, true)
        quad(a, b, c, d, (b - a).cross(d - a).unit(), cream)
        quad(b, a, d, c, (d - a).cross(b - a).unit(), cream)
    }
}

private fun ApartmentMesh.balconyDoor() = with(ApartmentFinishes) {
    box(-2.736f, .067f, 8.961f, -2.686f, 2.489f, 9.052f, dark, .008f)
    box(-1.403f, .067f, 8.961f, -1.354f, 2.489f, 9.052f, dark, .008f)
    box(-2.735f, .069f, 8.962f, -1.354f, .151f, 9.052f, dark, .01f)
    box(-2.735f, 2.43f, 8.962f, -1.354f, 2.489f, 9.052f, dark, .01f)
    tube(Vec3(-1.43f, .92f, 8.937f), Vec3(-1.43f, 1.21f, 8.937f), .019f, .019f, brass)
    tube(Vec3(-1.41f, .96f, 8.935f), Vec3(-1.379f, .96f, 8.982f), .015f, .015f, brass)
    tube(Vec3(-1.41f, 1.17f, 8.935f), Vec3(-1.379f, 1.17f, 8.982f), .015f, .015f, brass)
}

private fun ApartmentMesh.pane(left: Float, right: Float, z: Float) {
    quad(Vec3(left, .105f, z), Vec3(right, .105f, z), Vec3(right, 2.462f, z), Vec3(left, 2.462f, z),
        Vec3(0f, 0f, -1f), ApartmentFinishes.glass)
}

private fun ApartmentMesh.balcony() = with(ApartmentFinishes) {
    box(-3.40f, -.17f, 9.05f, 3.43f, -.018f, 11.30f, concrete)
    box(-3.41f, 2.73f, 9.14f, 3.46f, 2.89f, 11.03f, ceiling)
    railing(-3.30f, 11.20f, 3.35f, 11.20f, 24)
    railing(-3.30f, 9.14f, -3.30f, 11.20f, 7)
    railing(3.35f, 9.14f, 3.35f, 11.20f, 7)
    for (x in listOf(1.22f, 2.40f)) {
        for (z in listOf(9.66f, 10.12f)) {
            box(x - .034f, 0f, z - .034f, x + .034f, .43f, z + .034f, walnut, .012f)
        }
    }
    box(1.11f, .32f, 9.55f, 2.52f, .43f, 10.23f, walnut, .036f)
    box(1.14f, .43f, 9.57f, 2.49f, .58f, 10.19f, sand, .06f)
    box(1.17f, .45f, 9.55f, 2.45f, .91f, 9.69f, walnut, .036f)
    box(1.27f, .58f, 9.64f, 1.78f, .88f, 9.82f, olive, .065f)
    plant(2.93f, 10.67f, .84f, 97)
    plant(-2.93f, 10.88f, .59f, 32)
}

private fun ApartmentMesh.railing(x1: Float, z1: Float, x2: Float, z2: Float, count: Int) = with(ApartmentFinishes) {
    tube(Vec3(x1, 1.02f, z1), Vec3(x2, 1.02f, z2), .027f, .027f, dark, 8)
    tube(Vec3(x1, .17f, z1), Vec3(x2, .17f, z2), .015f, .015f, dark, 6)
    for (i in 0..count) {
        val x = blend(x1, x2, i / count.toFloat())
        val z = blend(z1, z2, i / count.toFloat())
        val size = if (i % 4 == 0) .023f else .010f
        box(x - size, .014f, z - size, x + size, 1.02f, z + size, dark)
    }
}

internal fun ApartmentMesh.soffitLight(x: Float, y: Float, z: Float) = with(ApartmentFinishes) {
    tube(Vec3(x, y - .016f, z), Vec3(x, y + .009f, z), .098f, .098f, dark)
    tube(Vec3(x, y - .019f, z), Vec3(x, y - .013f, z), .077f, .077f, warmLight)
}

private fun ApartmentMesh.exterior() = with(ApartmentFinishes) {
    box(-175f, -22f, -155f, 175f, 95f, 186f, Finish(0xFFFFFF, Surface.Sky))
    val facade = Finish(0xDBBFA5, Surface.Exterior)
    box(-3.54f, -24f, 3.30f, 3.57f, -.18f, 9.13f, facade)
    box(-3.54f, 2.99f, 3.33f, 3.58f, 8.81f, 9.14f, facade)
    for (story in -4..2) {
        if (story == 0) continue
        val level = story * 2.90f
        box(-3.47f, level - .19f, 9.1f, 3.51f, level, 11.12f, concrete)
    }
}
