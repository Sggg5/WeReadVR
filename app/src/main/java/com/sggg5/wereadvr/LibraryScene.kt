package com.sggg5.wereadvr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.simulation.CollisionCastHitMode
import com.pico.spatial.core.ecs.simulation.CollisionGroup
import com.pico.spatial.tracking.controller.ControllerActionData
import com.pico.spatial.tracking.controller.ControllerTrackingProvider
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView

/** A small procedural 3D scene; all dimensions are in metres. */
@Composable
internal fun LibraryScene(modifier: Modifier, hasLocal: Boolean, onBook: (Boolean) -> Unit) {
    val scene = remember { LibraryGeometry() }
    val latestOpen = rememberUpdatedState(onBook)
    val context = LocalContext.current
    val density = LocalDensity.current
    val converter = LocalPhysicalLengthConverter.current
    val provider = remember { ControllerTrackingProvider() }
    val actions = remember { MutableStateFlow<ControllerActionData?>(null) }
    DisposableEffect(scene, provider) {
        val listener = ControllerTrackingProvider.ControllerActionListener { actions.value = it }
        provider.addControllerActionListener(listener)
        provider.start()
        onDispose {
            provider.removeControllerActionListener(listener)
            provider.stop()
            scene.close()
        }
    }
    LaunchedEffect(scene, hasLocal) {
        var hand = -1
        var book: Entity? = null
        var previous = listOf(false, false)
        combine(provider.dataFlow, actions) { pose, state -> pose to state }.collect { (pose, state) ->
            if (state == null) return@collect
            val pressed = listOf(state.left.gripPressed, state.right.gripPressed)
            val poses = listOf(pose.left, pose.right)
            if (hand == -1) {
                for (index in pressed.indices) {
                    val controller = poses[index] ?: continue
                    if (!pressed[index] || previous[index]) continue
                    val origin = scene.root.convertPositionFrom(controller.position, null)
                    val rotation = scene.root.convertRotationFrom(controller.rotation, null)
                    val hit = scene.hitBook(origin, rotation.rotateVector(Vector3.BACK))
                    if (hit != null) {
                        hand = index
                        book = hit
                        break
                    }
                }
            }
            previous = pressed
            if (hand == -1) return@collect
            val holding = book ?: return@collect
            val controller = poses[hand]
            if (!pressed[hand]) {
                hand = -1
                book = null
                latestOpen.value(hasLocal && scene.isLocalBook(holding))
            } else if (controller != null) {
                val origin = scene.root.convertPositionFrom(controller.position, null)
                val rotation = scene.root.convertRotationFrom(controller.rotation, null)
                scene.moveBook(holding, origin + rotation.rotateVector(Vector3.BACK) * 0.28f)
            }
        }
    }
    SpatialView(
        modifier = modifier
            .pointerInput(scene, hasLocal) {
                detectSpatialTapGesture(context, TargetEntity.any(scene::isBook)) { tap ->
                    tap.targetEntity?.let { latestOpen.value(hasLocal && scene.isLocalBook(it)) }
                }
            }
            .pointerInput(scene, hasLocal) {
                var held: Entity? = null
                detectSpatialDragGesture(
                    context,
                    targetedToEntity = TargetEntity.any(scene::isBook),
                    onDragEnd = {
                        held?.let { latestOpen.value(hasLocal && scene.isLocalBook(it)) }
                        held = null
                    },
                    onDragCancel = { held?.let(scene::resetBook); held = null },
                ) { drag ->
                    val book = drag.targetEntity ?: return@detectSpatialDragGesture
                    held = book
                    fun metres(px: Float) = with(density) { converter.dpToLength(px.toDp(), LengthUnit.Meters) }
                    val delta = drag.dragAmount
                    scene.dragBook(book, Vector3(metres(delta.x), metres(-delta.y), metres(delta.z)))
                }
            },
        initial = { content, _ -> content.addEntity(scene.root) },
    )
}

private class LibraryGeometry {
    val root = Entity()
    private val meshes = mutableListOf<MeshResource>()
    private val materials = mutableListOf<UnlitMaterial>()

    private val shapes = mutableListOf<ShapeResource>()
    private val physics = PhysicsMaterialResource()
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
            val shape = ShapeResource.createBox(size).also { shapes.add(it) }
            book.components.set(InteractableComponent())
            book.components.set(CollisionComponent(collisionShape = listOf(shape), physicsMaterial = physics))
            books[book] = checkNotNull(book.components.get<TransformComponent>()) to home
        }
        box(Vector3(0.9f, 0.06f, 0.5f), Vector3(0f, -0.58f, 0.6f), wood)
        box(Vector3(0.08f, 0.34f, 0.08f), Vector3(-0.35f, -0.78f, 0.6f), dark)
        box(Vector3(0.08f, 0.34f, 0.08f), Vector3(0.35f, -0.78f, 0.6f), dark)
        box(Vector3(0.05f, 0.35f, 0.05f), Vector3(0.32f, -0.38f, 0.6f), gold)
        box(Vector3(0.18f, 0.10f, 0.18f), Vector3(0.32f, -0.18f, 0.6f), gold)
    }

    fun isBook(entity: Entity) = entity in books
    fun isLocalBook(entity: Entity) = books.keys.indexOf(entity) % 2 == 1
    fun moveBook(entity: Entity, position: Vector3) { books[entity]?.first?.setPosition(position) }
    fun resetBook(entity: Entity) { books[entity]?.let { (transform, home) -> transform.setPosition(home) } }
    fun dragBook(entity: Entity, delta: Vector3) {
        books[entity]?.first?.let { it.setPosition(it.position + delta) }
    }

    fun hitBook(origin: Vector3, direction: Vector3): Entity? =
        root.scene?.rayCast(
            origin, direction, 6f, CollisionCastHitMode.NEAREST,
            CollisionGroup(CollisionGroup.COLLISION_GROUP_DEFAULT), root,
        )?.results?.firstOrNull()?.entity?.takeIf(::isBook)

    private fun box(size: Vector3, position: Vector3, color: Color4, parent: Entity = root): Entity {
        val mesh = MeshResource.createBox(size, 0f).also { meshes.add(it) }
        val material = UnlitMaterial.create().apply { setBaseColor(color) }.also { materials.add(it) }
        return Entity().apply {
            components.set(ModelComponent(mesh, material))
            components.set(TransformComponent().apply { setPosition(position) })
        }.also(parent::addChild)
    }
    fun close() { root.destroy(); shapes.forEach { it.close() }; physics.close(); meshes.forEach { it.close() }; materials.forEach { it.close() } }
}
