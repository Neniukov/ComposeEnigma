package com.neniukov.composeenigma.ui.apartment

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal fun ApartmentMesh.furnishLiving() = with(ApartmentFinishes) {
    box(-.63f, .004f, 4.79f, 3.17f, .025f, 8.48f, Finish(0xC5B291, Surface.Rug), .011f)
    sofa()
    loungeChair()
    coffeeTable()
    mediaWall()
    plant(2.99f, 8.62f, 1.68f, 23)

    // A pair of large framed prints above the sofa.
    for ((z, color) in listOf(5.62f to 0xE5C5A3, 6.89f to 0xBB9779)) {
        box(3.338f, 1.34f, z, 3.373f, 2.42f, z + 1.01f, walnut, .014f)
        box(3.331f, 1.371f, z + .031f, 3.34f, 2.389f, z + .979f, Finish(color, Surface.Art))
    }

    val lamp = Vec3(2.95f, 0f, 4.72f)
    tube(lamp, lamp.copy(y = .033f), .16f, .16f, brass, 22)
    tube(lamp.copy(y = .026f), lamp.copy(y = 1.57f), .017f, .017f, brass)
    tube(lamp.copy(y = 1.49f), lamp.copy(y = 1.77f), .23f, .16f, cream, 28)
    tube(lamp.copy(y = 1.485f), lamp.copy(y = 1.49f), .196f, .196f, warmLight, 22)

    pendant(-.12f, 6.22f)
    pendant(.35f, 6.54f)
    pendant(-.22f, 6.82f)
}

private fun ApartmentMesh.sofa() = with(ApartmentFinishes) {
    for (x in listOf(2.18f, 3.12f)) {
        for (z in listOf(5.54f, 7.83f)) {
            tube(Vec3(x, .006f, z), Vec3(x, .16f, z), .025f, .031f, dark)
        }
    }
    box(2.055f, .145f, 5.36f, 3.29f, .415f, 8.03f, sand, .088f)
    box(2.98f, .34f, 5.41f, 3.29f, .98f, 7.98f, sand, .115f)
    box(2.035f, .35f, 5.36f, 3.16f, .68f, 5.62f, cream, .103f)
    box(2.035f, .35f, 7.75f, 3.16f, .68f, 8.03f, cream, .108f)
    for (i in 0..2) {
        val z = 5.626f + .703f * i
        box(2.075f, .397f, z, 3.006f, .592f, z + .686f, cream, .080f)
        box(2.82f, .545f, z + .013f, 3.106f, .973f, z + .681f, cream, .111f)
    }
    box(2.72f, .56f, 5.71f, 2.98f, .99f, 6.13f, rust, .10f, -.15f)
    box(2.70f, .56f, 7.15f, 2.97f, .98f, 7.59f, olive, .109f, .20f)
    box(2.61f, .554f, 7.49f, 2.83f, .90f, 7.80f, sand, .081f, -.22f)
    throwBlanket()
}

private fun ApartmentMesh.throwBlanket() = with(ApartmentFinishes) {
    val fabric = Finish(0x8B6B54, Surface.Linen)
    val edge = Finish(0xB19A77, Surface.Linen)
    val sections = listOf(
        Vec3(2.61f, .596f, 7.62f),
        Vec3(2.42f, .601f, 7.63f),
        Vec3(2.24f, .596f, 7.64f),
        Vec3(2.075f, .565f, 7.64f),
        Vec3(2.053f, .461f, 7.64f),
        Vec3(2.046f, .346f, 7.64f),
        Vec3(2.04f, .267f, 7.64f),
    )
    for (i in 0..15) {
        fun point(base: Vec3, column: Int) = base.copy(
            z = base.z - column * .024f,
            y = base.y + sin(column * 1.4f) * .008f,
        )
        for ((a, b) in sections.zipWithNext()) {
            val p = point(a, i)
            val q = point(b, i)
            val r = point(b, i + 1)
            val s = point(a, i + 1)
            quad(p, q, r, s, (r - q).cross(q - p).unit(), if (i in 2..3 || i in 12..13) edge else fabric)
        }
    }
}

private fun ApartmentMesh.loungeChair() = with(ApartmentFinishes) {
    for (x in listOf(1.78f, 2.53f)) {
        for (z in listOf(3.95f, 4.70f)) {
            tube(Vec3(x, 0f, z), Vec3(x + if (x < 2f) .055f else -.055f, .39f, z), .027f, .036f, walnut)
        }
    }
    box(1.69f, .32f, 3.88f, 2.64f, .49f, 4.75f, walnut, .051f, -.14f)
    box(1.74f, .43f, 3.91f, 2.56f, .61f, 4.72f, olive, .102f, -.14f)
    box(1.74f, .45f, 3.87f, 2.57f, 1.00f, 4.16f, olive, .125f, -.14f)
    box(1.66f, .55f, 3.94f, 1.78f, .69f, 4.67f, walnut, .042f, -.14f)
    box(2.53f, .55f, 3.94f, 2.68f, .69f, 4.67f, walnut, .042f, -.14f)
}

private fun ApartmentMesh.coffeeTable() = with(ApartmentFinishes) {
    val center = Vec3(1.10f, 0f, 6.66f)
    for (i in 0..2) {
        val angle = i * 2f * PI.toFloat() / 3f
        val x = center.x + cos(angle) * .34f
        val z = center.z + sin(angle) * .43f
        tube(Vec3(x, .016f, z), Vec3(blend(x, center.x, .30f), .39f, blend(z, center.z, .30f)),
            .027f, .041f, walnut)
    }
    ellipsoid(center.copy(y = .41f), Vec3(.54f, .053f, .69f), Finish(0x977052, Surface.Walnut), rings = 12, sides = 42)
    box(.82f, .456f, 6.30f, 1.14f, .499f, 6.57f, Finish(0x7B5A42, Surface.Art), .012f, .17f)
    box(.84f, .469f, 6.32f, 1.116f, .493f, 6.557f, bone, .005f, .17f)
    box(.999f, .497f, 6.28f, 1.235f, .524f, 6.47f, olive, .009f, -.25f)
    tube(Vec3(1.23f, .454f, 6.86f), Vec3(1.23f, .49f, 6.86f), .096f, .125f, terracotta, 24)
    ellipsoid(Vec3(1.23f, .488f, 6.86f), Vec3(.094f, .010f, .094f), walnut, rings = 4)
    tube(Vec3(.88f, .455f, 6.98f), Vec3(.88f, .64f, 6.98f), .067f, .041f, bone)
    for (i in 0..3) {
        tube(Vec3(.88f, .62f, 6.98f), Vec3(.84f + .027f * i, .78f + .047f * i, 7.06f - .046f * i),
            .004f, .001f, leaf, 5)
    }
}

private fun ApartmentMesh.mediaWall() = with(ApartmentFinishes) {
    box(-3.332f, .003f, 5.03f, -3.305f, 2.806f, 8.17f, Finish(0x816349, Surface.Walnut))
    for (i in 0..36) {
        val z = 5.038f + .0849f * i
        box(-3.298f, .006f, z, -3.256f, 2.809f, z + .052f, walnut, .007f)
    }
    box(-3.25f, .13f, 5.28f, -2.72f, .55f, 7.88f, walnut, .037f)
    box(-3.248f, .544f, 5.27f, -2.704f, .58f, 7.89f, bone, .014f)
    for (i in 0..3) {
        val z = 5.30f + .64f * i
        box(-2.735f, .18f, z, -2.715f, .517f, z + .61f, walnut, .007f)
    }
    box(-3.253f, .96f, 5.55f, -3.175f, 2.15f, 7.57f, dark, .026f)
    box(-3.177f, .987f, 5.577f, -3.165f, 2.123f, 7.543f, blackGlass, .008f)
    box(-3.064f, .581f, 5.99f, -2.917f, .651f, 7.09f, dark, .023f)

    val vase = Vec3(-2.96f, .58f, 5.56f)
    tube(vase, vase.copy(y = .83f), .065f, .083f, terracotta)
    tube(vase.copy(y = .83f), vase.copy(y = .92f), .083f, .037f, terracotta)
    box(-3.16f, .58f, 7.22f, -2.84f, .622f, 7.62f, Finish(0x686C56, Surface.Art), .008f, .09f)
    box(-3.12f, .618f, 7.27f, -2.84f, .653f, 7.57f, sand, .006f, -.12f)
}

private fun ApartmentMesh.pendant(x: Float, z: Float) = with(ApartmentFinishes) {
    val bottom = 2.06f + (x + .26f) * .38f
    tube(Vec3(x, 2.788f, z), Vec3(x, 2.812f, z), .045f, .045f, brass)
    tube(Vec3(x, bottom + .12f, z), Vec3(x, 2.789f, z), .004f, .004f, dark, 6)
    ellipsoid(Vec3(x, bottom, z), Vec3(.136f, .127f, .136f), warmLight, rings = 16, sides = 30)
    tube(Vec3(x, bottom + .115f, z), Vec3(x, bottom + .155f, z), .044f, .028f, brass)
}

internal fun ApartmentMesh.plant(x: Float, z: Float, height: Float, seed: Int) = with(ApartmentFinishes) {
    val random = Random(seed)
    val pot = height * .23f
    val potRadius = height * .122f
    tube(Vec3(x, .003f, z), Vec3(x, pot, z), potRadius * .72f, potRadius, terracotta, 20)
    tube(Vec3(x, pot * .9f, z), Vec3(x, pot, z), potRadius * 1.02f, potRadius * 1.03f, terracotta, 20)
    tube(Vec3(x, pot, z), Vec3(x, pot + .002f, z), potRadius * .87f, potRadius * .87f, walnut)
    val root = Vec3(x, pot, z)
    val trunk = Vec3(x + .026f, height * .85f, z - .018f)
    tube(root, trunk, height * .011f, height * .003f, walnut, 7)
    for (i in 0..19) {
        val angle = i * 2.39f
        val reach = height * (.12f + random.nextFloat() * .12f)
        val y = height * (.40f + i * .028f + random.nextFloat() * .10f)
        val end = Vec3(x + sin(angle) * reach, y, z + cos(angle) * reach)
        tube(root.copy(y = y - height * .17f), end, height * .003f, .002f, leaf, 5)
        val size = height * (.075f + random.nextFloat() * .032f)
        ellipsoid(
            end, Vec3(size, size * .115f, size * .49f),
            if (i % 3 == 0) youngLeaf else leaf, angle, rings = 5, sides = 9,
        )
    }
}
