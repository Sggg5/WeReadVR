package com.sggg5.wereadvr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlin.math.cos
import kotlin.math.sin
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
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

internal class BookMesh {
    private val restPosition = Vector3(0.365f, -0.038f, 0.10f)
    val root = Entity().apply {
        components.set(TransformComponent().apply {
            setPosition(restPosition)
            setScaleVector(Vector3(0.69f, 0.69f, 0.69f))
            setQuaternion(Quat(Vector3(1f, 0f, 0f), -0.55f))
        })
        enabled = false
    }
    private val resources = mutableListOf<Resource>()
    private val dynamic = mutableListOf<Resource>()
    private var spread: Entity? = null
    private val segments = mutableListOf<TransformComponent>()
    private val segmentCount = 6
    private val segmentWidth = 0.36f / segmentCount
    private var current: Spread? = null
    private data class Spread(val title: String, val pages: List<String>, val page: Int, val font: Int, val direction: Int)
    private val leaf = own(MeshResource.createPlane(0.36f, 0.48f), resources)
    private val bendLeaf = own(MeshResource.createPlane(segmentWidth + 0.0005f, 0.48f), resources)
    private val cover = own(MeshResource.createBox(Vector3(0.762f, 0.515f, 0.026f), 0f), resources)
    private val binding = solid(Color4(0.13f, 0.23f, 0.18f, 1f))
    private val paperEdges = solid(Color4(0.81f, 0.71f, 0.54f, 1f))
    private val edgeMesh = own(MeshResource.createBox(Vector3(0.355f, 0.475f, 0.018f), 0.006f), resources)

    private val physics = own(PhysicsMaterialResource(), resources)
    private val shape = own(ShapeResource.createBox(Vector3(0.35f, 0.47f, 0.014f)), resources)
    private val leftHit = hitTarget(-0.183f)
    private val rightHit = hitTarget(0.183f)

    val spineHit = hitTarget(0f, own(ShapeResource.createBox(Vector3(0.085f, 0.40f, 0.055f)), resources))
    private val rootTransform = checkNotNull(root.components.get<TransformComponent>())

    init {
        entity(root, cover, binding, Vector3(0f, 0f, -0.027f))
        for (x in listOf(-0.183f, 0.183f)) {
            entity(root, edgeMesh, paperEdges, Vector3(x, 0f, -0.011f))
        }
        val ribbon = own(MeshResource.createBox(Vector3(0.014f, 0.12f, 0.003f), 0f), resources)
        entity(root, ribbon, solid(Color4(0.58f, 0.19f, 0.12f, 1f)), Vector3(-0.043f, -0.213f, 0.006f))
    }

    fun placeAt(position: Vector3 = restPosition) {
        rootTransform.setPosition(Vector3(
            position.x.coerceIn(-0.42f, 0.47f),
            position.y.coerceIn(-0.18f, 0.28f),
            position.z.coerceIn(-0.22f, 0.33f),
        ))
    }

    fun carry(delta: Vector3) { placeAt(rootTransform.position + delta) }

    private fun solid(color: Color4) =
        own(UnlitMaterial.create().apply { setBaseColor(color) }, resources)

    fun isPage(entity: Entity) = entity == leftHit || entity == rightHit
    fun directionFor(entity: Entity) = if (entity == leftHit) -1 else 1

    private fun hitTarget(x: Float, hitShape: ShapeResource = shape) = Entity().apply {
        components.set(TransformComponent().apply { setPosition(Vector3(x, 0f, -0.008f)) })
        components.set(InteractableComponent())
        components.set(CollisionComponent(collisionShape = listOf(hitShape), physicsMaterial = physics))
        root.addChild(this)
    }

    fun show(title: String, pages: List<String>, page: Int, font: Int, direction: Int, fraction: Float) {
        val next = Spread(title, pages, page, font, direction)
        check(fraction in 0f..1f)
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
            segments.clear()
            if (direction != 0) addTurningLeaf(level, next)
        }
        poseTurningLeaf(direction, fraction)
    }

    private fun addTurningLeaf(parent: Entity, spread: Spread) {
        val direction = spread.direction
        val frontIndex = if (direction > 0) spread.page + 1 else spread.page
        val backIndex = if (direction > 0) spread.page + 2 else spread.page - 1
        val front = pageBitmap(spread, frontIndex, direction.toFloat())
        val back = pageBitmap(spread, backIndex, -direction.toFloat())
        try {
            for (index in 0 until segmentCount) {
                val section = Entity().apply { parent.addChild(this) }
                val transform = TransformComponent().also { section.components.set(it) }
                segments.add(transform)
                val frontStrip = if (direction > 0) index else segmentCount - 1 - index
                val backStrip = segmentCount - 1 - frontStrip
                addStrip(section, front, frontStrip, false)
                addStrip(section, back, backStrip, true)
            }
        } finally {
            front.recycle()
            back.recycle()
        }
    }

    private fun addStrip(parent: Entity, bitmap: Bitmap, index: Int, back: Boolean) {
        val width = bitmap.width / segmentCount
        val strip = Bitmap.createBitmap(bitmap, index * width, 0, width, bitmap.height)
        val material = try { pageMaterial(strip) } finally { strip.recycle() }
        entity(parent, bendLeaf, material, Vector3(0f, 0f, if (back) -0.001f else 0.001f), back)
    }

    private fun poseTurningLeaf(direction: Int, fraction: Float) {
        var x = direction * 0.003f
        var z = 0.004f
        val phase = fraction * Math.PI.toFloat()
        val curl = 0.64f * sin(phase)
        for ((index, transform) in segments.withIndex()) {
            val bend = (index + 0.5f) / segmentCount - 0.5f
            val angle = -direction * (phase + curl * bend * 2f)
            val dx = direction * segmentWidth * cos(angle)
            val dz = -direction * segmentWidth * sin(angle)
            transform.setPosition(Vector3(x + dx / 2f, 0f, z + dz / 2f))
            transform.setQuaternion(Quat(Vector3(0f, 1f, 0f), angle))
            x += dx
            z += dz
        }
    }

    private fun drawPage(parent: Entity, spread: Spread, page: Int, x: Float, z: Float) {
        val bitmap = pageBitmap(spread, page, x)
        val material = try { pageMaterial(bitmap) } finally { bitmap.recycle() }
        entity(parent, leaf, material, Vector3(x, 0f, z))
    }

    private fun pageBitmap(spread: Spread, page: Int, x: Float): Bitmap {
        val bitmap = Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(0xfff8eed9.toInt())
            val inner = if (x < 0f) 720f else 0f
            canvas.drawRect(0f, 0f, 720f, 960f, Paint().apply {
                shader = LinearGradient(inner, 0f, inner + if (x < 0f) -85f else 85f, 0f,
                    0x3470583a, 0x0070583a, Shader.TileMode.CLAMP)
            })
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xff34271f.toInt()
                typeface = Typeface.SERIF
                textSize = 26f
            }
            if (page in spread.pages.indices) {
                paint.textSize = 22f
                paint.color = 0xff6b654b.toInt()
                val heading = android.text.TextUtils.ellipsize(spread.title, paint, 590f,
                    android.text.TextUtils.TruncateAt.END).toString()
                canvas.drawText(heading, 58f, 72f, paint)
                paint.color = 0xffbfaa7f.toInt()
                canvas.drawRect(58f, 88f, 662f, 90f, paint)
                paint.color = 0xff64543e.toInt()
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText((page + 1).toString(), 360f, 905f, paint)
                paint.textAlign = Paint.Align.LEFT
                paint.color = 0xff2d2823.toInt()
            }
            val body = spread.pages.getOrNull(page).orEmpty()
            paint.textSize = spread.font * 1.55f
            fun layout() = StaticLayout.Builder.obtain(body, 0, body.length, paint, 604)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(9f, 1.08f).build()
            var text = layout()
            while (text.height > 720 && paint.textSize > 12f) {
                paint.textSize -= 1f
                text = layout()
            }
            canvas.save()
            canvas.translate(58f, 120f)
            text.draw(canvas)
            canvas.restore()
            return bitmap
        } catch (failure: Exception) {
            bitmap.recycle()
            throw failure
        }
    }

    private fun pageMaterial(bitmap: Bitmap): UnlitMaterial {
        val texture = own(TextureResource.create(bitmap), dynamic)
        return own(UnlitMaterial.create().apply {
            setBaseColor(Color4.WHITE)
            setBaseColorTextureParameter(MaterialTextureParameter(texture))
        }, dynamic)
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
