package io.github.n0valid.simpl3vr

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.meta.spatial.core.*
import com.meta.spatial.runtime.ReferenceSpace
import com.meta.spatial.toolkit.*
import com.meta.spatial.vr.VRFeature
import com.meta.spatial.vr.VrInputSystemType
import java.lang.ref.WeakReference

/** Runs inside the Quest compositor, separate from the Home task. */
class Immersive : AppSystemActivity() {
    private val ui = Handler(Looper.getMainLooper())
    private var libraryReady = false
    private var leaving = false
    private val startupDeadline = Runnable {
        if (!libraryReady && !leaving && !isFinishing && !isDestroyed) {
            VrStatus.step(this, "Timed out waiting for the VR library")
            returnHome()
        }
    }

    companion object {
        private val LIBRARY = R.id.library_panel
        private var current = WeakReference<Immersive>(null)
        @JvmStatic fun panelReady() {
            val owner = current.get() ?: return
            if (owner.libraryReady || owner.leaving) return
            owner.libraryReady = true
            owner.ui.removeCallbacks(owner.startupDeadline)
            VrStatus.step(owner,"Library displayed")
        }
        @JvmStatic fun leave(): Boolean {
            val owner = current.get() ?: return false
            owner.returnHome()
            return true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        VrStatus.begin(this)
        try {
            super.onCreate(savedInstanceState)
        } catch (error: RuntimeException) {
            VrStatus.failure(this,error)
            throw error
        } catch (error: LinkageError) {
            VrStatus.failure(this,error)
            throw error
        }
        current = WeakReference(this)
        VrStatus.step(this,"Spatial SDK started")
    }

    override fun onResume() {
        super.onResume()
        if (!libraryReady && !leaving) {
            ui.removeCallbacks(startupDeadline)
            ui.postDelayed(startupDeadline, 20000L)
        }
    }

    override fun onPause() {
        ui.removeCallbacks(startupDeadline)
        super.onPause()
    }

    override fun onDestroy() {
        ui.removeCallbacks(startupDeadline)
        if(current.get() === this)current.clear()
        super.onDestroy()
    }

    override fun registerFeatures(): List<SpatialFeature> = listOf(
        VRFeature(this, inputSystemType=VrInputSystemType.SIMPLE_CONTROLLER, handMicrogestureLocomotion=false)
    )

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
        try {
            super.onSceneReady()
            createLibrary()
        } catch (error: RuntimeException) {
            failedScene(error)
        } catch (error: LinkageError) {
            failedScene(error)
        }
    }

    private fun failedScene(error: Throwable) {
        VrStatus.failure(this,error)
        ui.post { if (!isFinishing && !isDestroyed) returnHome() }
    }

    private fun createLibrary() {
        VrStatus.step(this,"Creating VR scene")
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
        VrStatus.step(this,"Opening embedded library")
        Entity.create(listOf(Panel(LIBRARY), Transform(Pose(Vector3(0f,-0.08f,1.65f)))))
    }

    private fun returnHome() {
        if(leaving)return
        leaving = true
        ui.removeCallbacks(startupDeadline)
        val panel = Intent(this, Main::class.java).setAction(Intent.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("transition",true)
        val launch = PendingIntent.getActivity(this,0,panel,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try {
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("extra_launch_in_home_pending_intent", launch))
        } catch (error: RuntimeException) {
            try { startActivity(panel) }
            catch (fallback: RuntimeException) { VrStatus.failure(this,fallback) }
        }
        finish()
    }
}
