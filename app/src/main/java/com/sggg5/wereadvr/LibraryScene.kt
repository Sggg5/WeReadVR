package com.sggg5.wereadvr

import com.pico.spatial.core.ecs.CollisionComponent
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

    private val shapes = mutableListOf<ShapeResource>()
    private val physics = PhysicsMaterialResource().also { it.toGlobal() }
    private val books = linkedMapOf<Entity, Pair<TransformComponent, Vector3>>()

    init {
        val dark = Color4(0.28f, 0.15f, 0.09f, 1f)
        val wood = Color4(0.49f, 0.30f, 0.17f, 1f)
        val gold = Color4(0.82f, 0.63f, 0.34f, 1f)
        box(Vector3(1.3f, 0.05f, 0.36f), Vector3(0f, -0.38f, 0f), wood)
        box(Vector3(1.3f, 0.05f, 0.36f), Vector3(0f, 0.08f, 0f), wood)
        box(Vector3(1.3f, 0.05f, 0.36f), Vector3(0f, 0.54f, 0f), wood)
        box(Vector3(0.05f, 0.97f, 0.36f), Vector3(-0.63f, 0.08f, 0f), dark)
        box(Vector3(0.05f, 0.97f, 0.36f), Vector3(0.63f, 0.08f, 0f), dark)
        box(Vector3(1.3f, 0.97f, 0.03f), Vector3(0f, 0.08f, -0.17f), dark)
        val colors = listOf(Color4(0.46f, 0.20f, 0.15f, 1f), Color4(0.18f, 0.30f, 0.26f, 1f), Color4(0.20f, 0.27f, 0.39f, 1f), gold)
        for (i in 0 until 8) {
            val x = -0.52f + i * 0.145f
            val size = Vector3(0.11f, 0.33f, 0.21f)
            val home = Vector3(x, -0.19f, 0f)
            val book = box(size, home, colors[i % colors.size])
            box(Vector3(0.08f, 0.29f, 0.18f), Vector3(0f, 0.01f, 0.02f), gold, book)
            box(Vector3(0.085f, 0.008f, 0.005f), Vector3(0f, 0.095f, 0.108f), gold, book)
            val shape = ShapeResource.createBox(size).also { it.toGlobal(); shapes.add(it) }
            book.components.set(InteractableComponent())
            book.components.set(CollisionComponent(collisionShape = listOf(shape), physicsMaterial = physics))
            books[book] = checkNotNull(book.components.get<TransformComponent>()) to home
        }
        // Desk, its angled reading board, a lamp, and four legs remain visible while reading.
        box(Vector3(0.64f, 0.044f, 0.53f), Vector3(0.365f, -0.225f, 0.062f), wood, root)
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

    fun isOverDesk(entity: Entity): Boolean {
        val position = books[entity]?.first?.position ?: return false
        // Convert the shelf-local position back to the shared volume.
        val x = -0.34f + position.x * 0.55f
        val y = 0.10f + position.y * 0.55f
        val z = -0.10f + position.z * 0.55f
        return x in 0.04f..0.69f && y in -0.25f..0.37f && z in -0.22f..0.36f
    }

    fun dragBook(entity: Entity, delta: Vector3) {
        books[entity]?.first?.let { it.setPosition(it.position + delta * (1f / 0.55f)) }
    }


    private fun box(size: Vector3, position: Vector3, color: Color4, parent: Entity = shelf): Entity {
        val mesh = MeshResource.createBox(size, 0f).also { it.toGlobal(); meshes.add(it) }
        val material = UnlitMaterial.create().apply { setBaseColor(color) }.also { it.toGlobal(); materials.add(it) }
        return Entity().apply {
            components.set(ModelComponent(mesh, material))
            components.set(TransformComponent().apply { setPosition(position) })
        }.also(parent::addChild)
    }
    fun close() { root.destroy(); shapes.forEach { it.close() }; physics.close(); meshes.forEach { it.close() }; materials.forEach { it.close() } }
}
