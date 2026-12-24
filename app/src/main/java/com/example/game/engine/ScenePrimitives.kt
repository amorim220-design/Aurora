package com.example.game.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Biblioteca de geometrias 3D procedurais (OpenGL ES 3.0) com normais externas
 * e orientação anti-horária (CCW) verificada para renderização sólida com GL_CULL_FACE.
 */
class ScenePrimitives {

  data class MeshData(
    val vertexBuffer: FloatBuffer,
    val normalBuffer: FloatBuffer,
    val vertexCount: Int
  )

  lateinit var cube: MeshData
    private set
  lateinit var cylinder: MeshData
    private set
  lateinit var cone: MeshData
    private set
  lateinit var crystal: MeshData
    private set

  fun init() {
    cube = buildCube()
    cylinder = buildCappedCylinder(segments = 16)
    cone = buildCone(segments = 12)
    crystal = buildOctahedron()
  }

  private fun buildCube(): MeshData {
    val verts = floatArrayOf(
      // Front (+Z)
      -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f,
      -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
      // Back (-Z)
      -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f,
      -0.5f, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, -0.5f, -0.5f,
      // Left (-X)
      -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
      -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, -0.5f,
      // Right (+X)
      0.5f, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f,
      0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, 0.5f,
      // Top (+Y)
      -0.5f, 0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f,
      -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f,
      // Bottom (-Y)
      -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f,
      -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f
    )
    val norms = floatArrayOf(
      0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f,
      0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f,
      -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f,
      1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f,
      0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f,
      0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f
    )
    return MeshData(toBuffer(verts), toBuffer(norms), verts.size / 3)
  }

  private fun buildCappedCylinder(segments: Int): MeshData {
    val verts = mutableListOf<Float>()
    val norms = mutableListOf<Float>()
    for (i in 0 until segments) {
      val a1 = (i.toFloat() / segments) * 2f * PI.toFloat()
      val a2 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
      val x1 = cos(a1) * 0.5f
      val z1 = sin(a1) * 0.5f
      val x2 = cos(a2) * 0.5f
      val z2 = sin(a2) * 0.5f

      // Lateral externa CCW
      verts.addAll(listOf(x1, -0.5f, z1, x1, 0.5f, z1, x2, 0.5f, z2))
      norms.addAll(listOf(x1 * 2f, 0f, z1 * 2f, x1 * 2f, 0f, z1 * 2f, x2 * 2f, 0f, z2 * 2f))
      verts.addAll(listOf(x1, -0.5f, z1, x2, 0.5f, z2, x2, -0.5f, z2))
      norms.addAll(listOf(x1 * 2f, 0f, z1 * 2f, x2 * 2f, 0f, z2 * 2f, x2 * 2f, 0f, z2 * 2f))

      // Tampa superior (+Y)
      verts.addAll(listOf(0f, 0.5f, 0f, x2, 0.5f, z2, x1, 0.5f, z1))
      norms.addAll(listOf(0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f))
    }
    return MeshData(toBuffer(verts.toFloatArray()), toBuffer(norms.toFloatArray()), verts.size / 3)
  }

  /**
   * Cone / Pirâmide com ápice em y = +0.5 e base em y = -0.5 (raio 0.5).
   * Ideal para pinheiros em camadas, picos montanhosos, escarpas vulcânicas e torres.
   */
  private fun buildCone(segments: Int): MeshData {
    val verts = mutableListOf<Float>()
    val norms = mutableListOf<Float>()
    val slopeY = 0.5f
    for (i in 0 until segments) {
      val a1 = (i.toFloat() / segments) * 2f * PI.toFloat()
      val a2 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
      val x1 = cos(a1) * 0.5f
      val z1 = sin(a1) * 0.5f
      val x2 = cos(a2) * 0.5f
      val z2 = sin(a2) * 0.5f

      // Triângulo lateral externo CCW: base1 -> ápice -> base2
      verts.addAll(listOf(x1, -0.5f, z1, 0f, 0.5f, 0f, x2, -0.5f, z2))

      val n1 = normalize3(x1 * 2f, slopeY, z1 * 2f)
      val n2 = normalize3(x2 * 2f, slopeY, z2 * 2f)
      val nMid = normalize3((x1 + x2), slopeY, (z1 + z2))
      norms.addAll(listOf(n1[0], n1[1], n1[2], nMid[0], nMid[1], nMid[2], n2[0], n2[1], n2[2]))
    }
    return MeshData(toBuffer(verts.toFloatArray()), toBuffer(norms.toFloatArray()), verts.size / 3)
  }

  /**
   * Octaedro facetado (cristal de 8 faces) com vértices em ±0.5 nos eixos X/Z e ±0.7 em Y.
   */
  private fun buildOctahedron(): MeshData {
    val top = floatArrayOf(0f, 0.72f, 0f)
    val bot = floatArrayOf(0f, -0.72f, 0f)
    val ring = arrayOf(
      floatArrayOf(0.5f, 0f, 0f),
      floatArrayOf(0f, 0f, 0.5f),
      floatArrayOf(-0.5f, 0f, 0f),
      floatArrayOf(0f, 0f, -0.5f)
    )
    val verts = mutableListOf<Float>()
    val norms = mutableListOf<Float>()

    for (i in 0 until 4) {
      val p1 = ring[i]
      val p2 = ring[(i + 1) % 4]
      // Face superior CCW: p1 -> top -> p2
      addFace(verts, norms, p1, top, p2)
      // Face inferior CCW: p2 -> bot -> p1
      addFace(verts, norms, p2, bot, p1)
    }
    return MeshData(toBuffer(verts.toFloatArray()), toBuffer(norms.toFloatArray()), verts.size / 3)
  }

  private fun addFace(
    verts: MutableList<Float>,
    norms: MutableList<Float>,
    a: FloatArray,
    b: FloatArray,
    c: FloatArray
  ) {
    val ux = b[0] - a[0]
    val uy = b[1] - a[1]
    val uz = b[2] - a[2]
    val vx = c[0] - a[0]
    val vy = c[1] - a[1]
    val vz = c[2] - a[2]
    val n = normalize3(
      uy * vz - uz * vy,
      uz * vx - ux * vz,
      ux * vy - uy * vx
    )
    verts.addAll(listOf(a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2]))
    repeat(3) {
      norms.addAll(listOf(n[0], n[1], n[2]))
    }
  }

  private fun normalize3(x: Float, y: Float, z: Float): FloatArray {
    val len = sqrt(x * x + y * y + z * z).coerceAtLeast(0.0001f)
    return floatArrayOf(x / len, y / len, z / len)
  }

  private fun toBuffer(data: FloatArray): FloatBuffer =
    ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
      put(data)
      position(0)
    }
}
