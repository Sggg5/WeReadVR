package com.sggg5.wereadvr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MaterialTextureParameter
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.Resource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView

@Composable
internal fun SpatialBook(
    title: String,
    pages: List<String>,
    page: Int,
    font: Int,
    direction: Int,
    fraction: Float,
    modifier: Modifier,
    onTurn: (Int) -> Unit,
) {
    val book = remember { BookMesh() }
    val context = LocalContext.current
    val turn = rememberUpdatedState(onTurn)
    DisposableEffect(book) { onDispose { book.close() } }
    SpatialView(
        modifier = modifier.pointerInput(book) {
            detectSpatialTapGesture(context, TargetEntity.any(book::isPage)) { tap ->
                tap.targetEntity?.let { turn.value(book.directionFor(it)) }
            }
        },
        update = { _, _ -> book.show(title, pages, page, font, direction, fraction) },
        initial = { content, _ -> content.addEntity(book.root) },
    )
}

private class BookMesh {
    val root = Entity()
    private val resources = mutableListOf<Resource>()
    private val dynamic = mutableListOf<Resource>()
    private var spread: Entity? = null
    private var pivot: TransformComponent? = null
    private var current: Spread? = null
    private data class Spread(val title: String, val pages: List<String>, val page: Int, val font: Int, val direction: Int)
    private val leaf = own(MeshResource.createPlane(0.36f, 0.48f), resources)
    private val cover = own(MeshResource.createBox(Vector3(0.762f, 0.515f, 0.026f), 0f), resources)
    private val binding = own(UnlitMaterial.create().apply { setBaseColor(Color4(0.27f, 0.10f, 0.055f, 1f)) }, resources)

    private val physics = own(PhysicsMaterialResource(), resources)
    private val shape = own(ShapeResource.createBox(Vector3(0.35f, 0.47f, 0.014f)), resources)
    private val leftHit = hitTarget(-0.183f)
    private val rightHit = hitTarget(0.183f)

    init { entity(root, cover, binding, Vector3(0f, 0f, -0.027f)) }

    fun isPage(entity: Entity) = entity == leftHit || entity == rightHit
    fun directionFor(entity: Entity) = if (entity == leftHit) -1 else 1

    private fun hitTarget(x: Float) = Entity().apply {
        components.set(TransformComponent().apply { setPosition(Vector3(x, 0f, -0.008f)) })
        components.set(InteractableComponent())
        components.set(CollisionComponent(collisionShape = listOf(shape), physicsMaterial = physics))
        root.addChild(this)
    }

    fun show(title: String, pages: List<String>, page: Int, font: Int, direction: Int, fraction: Float) {
        val next = Spread(title, pages, page, font, direction)
        if (next != current) {
            spread?.destroy()
            dynamic.asReversed().forEach { it.close() }
            dynamic.clear()
            current = next
            val level = Entity().also { root.addChild(it) }
            spread = level
            val left = if (direction < 0) page - 2 else page
            val right = if (direction > 0) page + 3 else page + 1
            drawPage(level, next, left, -0.183f, 0f)
            drawPage(level, next, right, 0.183f, 0f)
            pivot = null
            if (direction != 0) {
                val hinge = Entity().also { level.addChild(it) }
                pivot = TransformComponent().apply { setPosition(Vector3(0f, 0f, 0.003f)) }
                hinge.components.set(checkNotNull(pivot))
                val x = direction * 0.183f
                drawPage(hinge, next, if (direction > 0) page + 1 else page, x, 0.002f)
                drawPage(hinge, next, if (direction > 0) page + 2 else page - 1, x, -0.002f, back = true)
            }
        }
        pivot?.setQuaternion(Quat(Vector3(0f, 1f, 0f), -direction * fraction * Math.PI.toFloat()))
    }

    private fun drawPage(parent: Entity, spread: Spread, page: Int, x: Float, z: Float, back: Boolean = false) {
        val bitmap = Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888)
        val texture = try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(0xfffff6e3.toInt())
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xff34271f.toInt()
                typeface = Typeface.SERIF
                textSize = 26f
            }
            canvas.drawText((page + 1).takeIf { page in spread.pages.indices }?.toString().orEmpty(), 48f, 900f, paint)
            val body = spread.pages.getOrNull(page).orEmpty()
            paint.textSize = spread.font * 1.55f
            fun layout() = StaticLayout.Builder.obtain(body, 0, body.length, paint, 624)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(6f, 1f).build()
            var text = layout()
            while (text.height > 796 && paint.textSize > 12f) {
                paint.textSize -= 1f
                text = layout()
            }
            canvas.save()
            canvas.translate(48f, 52f)
            text.draw(canvas)
            canvas.restore()
            own(TextureResource.create(bitmap), dynamic)
        } finally { bitmap.recycle() }
        val material = own(UnlitMaterial.create().apply {
            setBaseColor(Color4.WHITE)
            setBaseColorTextureParameter(MaterialTextureParameter(texture))
        }, dynamic)
        entity(parent, leaf, material, Vector3(x, 0f, z), back)
    }

    private fun entity(
        parent: Entity, mesh: MeshResource, material: UnlitMaterial, position: Vector3, back: Boolean = false,
    ) {
        parent.addChild(Entity().apply {
            components.set(ModelComponent(mesh, material))
            components.set(TransformComponent().apply {
                setPosition(position)
                if (back) setQuaternion(Quat(Vector3(0f, 1f, 0f), Math.PI.toFloat()))
            })
        })
    }

    private fun <T : Resource> own(resource: T, owner: MutableList<Resource>): T {
        resource.toGlobal()
        owner.add(resource)
        return resource
    }

    fun close() {
        root.destroy()
        dynamic.asReversed().forEach { it.close() }
        resources.asReversed().forEach { it.close() }
    }
}
