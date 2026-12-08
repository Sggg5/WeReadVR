package com.sggg5.wereadvr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.resource.MaterialTextureParameter
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3

internal class LibraryGeometry {
    val root = Entity()
    private val shelf = Entity().apply {
        components.set(TransformComponent().apply {
            setPosition(Vector3(-0.34f, 0.10f, -0.10f))
            setScaleVector(Vector3(0.55f, 0.55f, 0.55f))
        })
        root.addChild(this)
    }
    private val meshes = mutableListOf<MeshResource>()
    private val materials = mutableListOf<UnlitMaterial>()
    private val textures = mutableListOf<TextureResource>()

    private val shapes = mutableListOf<ShapeResource>()
    private val physics = PhysicsMaterialResource().also { it.toGlobal() }
    private val books = linkedMapOf<Entity, Pair<TransformComponent, Vector3>>()

    init {
        val dark = Color4(0.20f, 0.115f, 0.075f, 1f)
        val wood = Color4(0.43f, 0.265f, 0.15f, 1f)
        val edge = Color4(0.58f, 0.38f, 0.23f, 1f)
        val gold = Color4(0.72f, 0.53f, 0.29f, 1f)
        val green = Color4(0.15f, 0.25f, 0.20f, 1f)
        for (y in listOf(-0.38f, 0.08f, 0.54f)) {
            box(Vector3(1.30f, 0.052f, 0.36f), Vector3(0f, y, 0f), wood, radius = 0.008f)
            box(Vector3(1.26f, 0.013f, 0.012f), Vector3(0f, y + 0.012f, 0.181f), edge)
        }
        for (x in listOf(-0.63f, 0.63f)) {
            box(Vector3(0.069f, 0.97f, 0.36f), Vector3(x, 0.08f, 0f), dark, radius = 0.012f)
        }
        box(Vector3(1.24f, 0.91f, 0.038f), Vector3(0f, 0.08f, -0.166f), green)
        for (i in -8..8) {
            box(Vector3(0.016f, 0.90f, 0.018f), Vector3(i * 0.068f, 0.08f, -0.139f),
                if (i % 2 == 0) Color4(0.18f, 0.29f, 0.23f, 1f) else green)
        }
        val styles = listOf(
            Triple(0xff244435.toInt(), "林间来信", 0.32f),
            Triple(0xff773e30.toInt(), "本地书", 0.27f),
            Triple(0xff374656.toInt(), "林间来信", 0.35f),
            Triple(0xff68583a.toInt(), "本地书", 0.29f),
        )
        for (i in 0 until 8) {
            val (cover, name, height) = styles[i % styles.size]
            val x = -0.51f + (i % 4) * 0.21f + (if (i >= 4) 0.22f else 0f)
            val bottom = if (i >= 4) 0.11f else -0.352f
            val width = if (i % 3 == 0) 0.148f else 0.126f
            val size = Vector3(width, height, 0.19f)
            val home = Vector3(x, bottom + height / 2f, 0.013f)
            val color = Color4((cover shr 16 and 255) / 255f, (cover shr 8 and 255) / 255f, (cover and 255) / 255f, 1f)
            val book = box(size, home, color, radius = 0.009f)
            box(Vector3(width - 0.023f, height - 0.032f, 0.145f),
                Vector3(0.001f, 0f, -0.029f), Color4(0.77f, 0.67f, 0.52f, 1f), book, 0.004f)
            spine(book, width, height, cover, name)
            val shape = ShapeResource.createBox(size).also { it.toGlobal(); shapes.add(it) }
            book.components.set(InteractableComponent())
            book.components.set(CollisionComponent(collisionShape = listOf(shape), physicsMaterial = physics))
            books[book] = checkNotNull(book.components.get<TransformComponent>()) to home
        }
        // Desk, its angled reading board, a lamp, and four legs remain visible while reading.
        box(Vector3(0.64f, 0.044f, 0.53f), Vector3(0.365f, -0.225f, 0.062f), wood, root, 0.011f)
        box(Vector3(0.62f, 0.013f, 0.008f), Vector3(0.365f, -0.219f, 0.33f), edge, root)
        for (x in listOf(0.095f, 0.635f)) {
            for (z in listOf(-0.15f, 0.27f)) {
                box(Vector3(0.045f, 0.23f, 0.045f), Vector3(x, -0.36f, z), dark, root)
            }
        }
        box(Vector3(0.52f, 0.09f, 0.065f), Vector3(0.365f, -0.165f, -0.10f), dark, root)
        box(Vector3(0.075f, 0.017f, 0.075f), Vector3(0.627f, -0.195f, -0.11f), gold, root)
        box(Vector3(0.018f, 0.29f, 0.018f), Vector3(0.627f, -0.052f, -0.11f), gold, root)
        box(Vector3(0.105f, 0.047f, 0.09f), Vector3(0.60f, 0.096f, -0.11f), dark, root)
        box(Vector3(0.09f, 0.011f, 0.077f), Vector3(0.60f, 0.068f, -0.11f),
            Color4(1f, 0.84f, 0.53f, 1f), root)
    }


    fun isBook(entity: Entity) = entity in books
    fun isLocalBook(entity: Entity) = books.keys.indexOf(entity) % 2 == 1
    fun resetBook(entity: Entity) {
        books[entity]?.let { (transform, home) -> transform.setPosition(home) }
    }

    fun positionOf(entity: Entity): Vector3? =
        books[entity]?.first?.let { root.convertPositionFrom(Vector3.ZERO, entity) }

    fun dragBook(entity: Entity, delta: Vector3) {
        books[entity]?.first?.let { it.setPosition(it.position + delta * (1f / 0.55f)) }
    }


    private fun spine(book: Entity, width: Float, height: Float, cover: Int, title: String) {
        val bitmap = Bitmap.createBitmap(192, 432, Bitmap.Config.ARGB_8888)
        val texture = try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(cover)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xffcfab72.toInt()
                textAlign = Paint.Align.CENTER
                textSize = 33f
                typeface = Typeface.create("serif", Typeface.BOLD)
            }
            canvas.drawRect(24f, 48f, 168f, 51f, paint)
            canvas.drawRect(24f, 369f, 168f, 372f, paint)
            title.forEachIndexed { index, char ->
                canvas.drawText(char.toString(), 96f, 128f + 55f * index, paint)
            }
            canvas.drawCircle(96f, 339f, 5f, paint)
            TextureResource.create(bitmap).also { it.toGlobal(); textures.add(it) }
        } finally { bitmap.recycle() }
        val mesh = MeshResource.createPlane(width - 0.011f, height - 0.012f).also { it.toGlobal(); meshes.add(it) }
        val material = UnlitMaterial.create().apply {
            setBaseColor(Color4.WHITE)
            setBaseColorTextureParameter(MaterialTextureParameter(texture))
        }.also { it.toGlobal(); materials.add(it) }
        book.addChild(Entity().apply {
            components.set(ModelComponent(mesh, material))
            components.set(TransformComponent().apply { setPosition(Vector3(0f, 0f, 0.097f)) })
        })
    }

    private fun box(
        size: Vector3, position: Vector3, color: Color4, parent: Entity = shelf, radius: Float = 0f,
    ): Entity {
        val mesh = MeshResource.createBox(size, radius).also { it.toGlobal(); meshes.add(it) }
        val material = UnlitMaterial.create().apply { setBaseColor(color) }.also { it.toGlobal(); materials.add(it) }
        return Entity().apply {
            components.set(ModelComponent(mesh, material))
            components.set(TransformComponent().apply { setPosition(position) })
        }.also(parent::addChild)
    }

    fun close() {
        root.destroy()
        shapes.forEach { it.close() }
        physics.close()
        meshes.forEach { it.close() }
        materials.forEach { it.close() }
        textures.forEach { it.close() }
    }
}
