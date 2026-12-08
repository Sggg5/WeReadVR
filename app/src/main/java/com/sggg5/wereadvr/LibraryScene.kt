package com.sggg5.wereadvr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
internal fun LibraryScene(modifier: Modifier = Modifier) {
    val scene = remember { LibraryGeometry() }
    DisposableEffect(scene) { onDispose { scene.close() } }
    SpatialView(modifier = modifier, initial = { content, _ -> content.addEntity(scene.root) })
}

private class LibraryGeometry {
    val root = Entity()
    private val meshes = mutableListOf<MeshResource>()
    private val materials = mutableListOf<UnlitMaterial>()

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
            box(Vector3(0.11f, 0.33f, 0.21f), Vector3(x, -0.19f, 0f), colors[i % colors.size])
            box(Vector3(0.105f, 0.29f, 0.015f), Vector3(x, -0.19f, 0.112f), gold)
        }
        box(Vector3(0.9f, 0.06f, 0.5f), Vector3(0f, -0.58f, 0.6f), wood)
        box(Vector3(0.08f, 0.34f, 0.08f), Vector3(-0.35f, -0.78f, 0.6f), dark)
        box(Vector3(0.08f, 0.34f, 0.08f), Vector3(0.35f, -0.78f, 0.6f), dark)
        box(Vector3(0.05f, 0.35f, 0.05f), Vector3(0.32f, -0.38f, 0.6f), gold)
        box(Vector3(0.18f, 0.10f, 0.18f), Vector3(0.32f, -0.18f, 0.6f), gold)
    }

    private fun box(size: Vector3, position: Vector3, color: Color4) {
        val mesh = MeshResource.createBox(size, 0f).also { meshes.add(it) }
        val material = UnlitMaterial.create().apply { setBaseColor(color) }.also { materials.add(it) }
        root.addChild(Entity().apply {
            components.set(ModelComponent(mesh, material))
            components.set(TransformComponent().apply { setPosition(position) })
        })
    }
    fun close() { root.destroy(); meshes.forEach { it.close() }; materials.forEach { it.close() } }
}
