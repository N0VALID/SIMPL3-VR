package io.github.n0valid.simpl3vr

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import com.meta.spatial.core.*
import com.meta.spatial.runtime.ReferenceSpace
import com.meta.spatial.toolkit.*
import com.meta.spatial.vr.VRFeature
import java.lang.ref.WeakReference

/** Runs inside the Quest compositor, separate from the Home task. */
class Immersive : AppSystemActivity() {
    companion object {
        private const val LIBRARY = 1301
        private var current = WeakReference<Immersive>(null)
        @JvmStatic fun leave(): Boolean {
            val owner = current.get() ?: return false
            owner.returnHome()
            return true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        current = WeakReference(this)
    }

    override fun registerFeatures(): List<SpatialFeature> = listOf(VRFeature(this))

    override fun registerPanels(): List<PanelRegistration> = listOf(
        ActivityPanelRegistration(
            registrationId = LIBRARY,
            classIdCreator = { SpatialPanel::class.java },
            settingsCreator = {
                UIPanelSettings(
                    shape = CylinderShapeOptions(radius=1.65f, width=2.56f, height=1.44f),
                    display = DpDisplayOptions(width=1152f, height=648f, dpi=280)
                )
            }
        )
    )

    override fun onSceneReady() {
        super.onSceneReady()
        scene.setReferenceSpace(ReferenceSpace.LOCAL)
        scene.setViewOrigin(0f,0f,0f,0f)
        scene.enableHolePunching(true)
        Entity.create(listOf(
            Mesh(Uri.parse("mesh://skybox"), hittable=MeshCollision.NoCollision),
            Material().apply {
                baseTextureAndroidResourceId = R.drawable.night
                unlit = true
            },
            Transform(Pose(Vector3(0f,0f,0f)))
        ))
        Entity.create(listOf(Panel(LIBRARY), Transform(Pose(Vector3(0f,-0.08f,1.65f)))))
    }

    private fun returnHome() {
        val panel = Intent(this, Main::class.java).setAction(Intent.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("transition",true)
        val launch = PendingIntent.getActivity(this,0,panel,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra("extra_launch_in_home_pending_intent", launch))
        finish()
    }
}
