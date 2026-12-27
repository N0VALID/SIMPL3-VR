package io.github.n0valid.simpl3vr

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.meta.spatial.core.*
import com.meta.spatial.runtime.ButtonBits
import com.meta.spatial.runtime.ReferenceSpace
import com.meta.spatial.runtime.SessionState
import com.meta.spatial.toolkit.*
import com.meta.spatial.vr.LocomotionSystem
import com.meta.spatial.vr.VRFeature
import com.meta.spatial.vr.VrInputSystemType
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

/** Runs inside the Quest compositor, separate from the Home task. */
class Immersive : AppSystemActivity() {
    private val ui = Handler(Looper.getMainLooper())
    @Volatile private var libraryReady = false
    @Volatile private var leaving = false
    @Volatile private var focused = false
    @Volatile private var lastTick = 0L
    private val resetRequested = AtomicBoolean()
    private val motion = RoomMotion()
    private var movementFailed = false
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
        @JvmStatic fun resetView() {
            current.get()?.resetRequested?.set(true)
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
        lastTick = 0L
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
        // This room has no teleport surface. Keep the SDK's panel rays and handle sticks here.
        systemManager.tryFindSystem<LocomotionSystem>()?.enableLocomotion(false)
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

    override fun onSessionStateChanged(state: SessionState) {
        super.onSessionStateChanged(state)
        focused = state == SessionState.FOCUSED
        lastTick = 0L
    }

    override fun onRecenter(isUserInitiated: Boolean) {
        super.onRecenter(isUserInitiated)
        resetRequested.set(true)
    }

    override fun onSceneTick() {
        super.onSceneTick()
        if (!libraryReady || !focused || leaving) return
        try {
            // Only touch the scene on its own thread, including requests from the Android panel.
            if (resetRequested.getAndSet(false)) {
                scene.setViewOrigin(0f, 0f, 0f, 0f)
                lastTick = 0L
                return
            }
            if (!movementFailed) moveViewer()
        } catch (error: RuntimeException) {
            // Leave the library usable if the headset cannot provide controller data.
            movementFailed = true
            VrStatus.failure(this, error)
        }
    }

    private fun buttons(hand: Entity): Int {
        if (hand == Entity.nullEntity()) return 0
        val controller = hand.tryGetComponent<Controller>() ?: return 0
        return try {
            if (controller.isActive && controller.type == ControllerType.CONTROLLER)
                controller.buttonState else 0
        } finally {
            controller.recycle()
        }
    }

    private fun moveViewer() {
        val avatar = systemManager.tryFindSystem<PlayerBodyAttachmentSystem>()
            ?.tryGetLocalPlayerAvatarBody() ?: return
        val down = try {
            buttons(avatar.leftHand) or buttons(avatar.rightHand)
        } finally {
            avatar.recycle()
        }
        fun held(mask: Int) = (down and mask) != 0
        val now = System.nanoTime()
        val prev = lastTick
        lastTick = now
        val side = held(ButtonBits.ButtonThumbLR).compareTo(held(ButtonBits.ButtonThumbLL))
        val ahead = held(ButtonBits.ButtonThumbLU).compareTo(held(ButtonBits.ButtonThumbLD))
        val turn = held(ButtonBits.ButtonThumbRR).compareTo(held(ButtonBits.ButtonThumbRL))
        val center = held(ButtonBits.ButtonY)
        if (prev == 0L) motion.requireNeutral()
        if (!motion.ready(side, ahead, turn, center)) return
        if (center) {
            scene.setViewOrigin(0f, 0f, 0f, 0f)
            motion.requireNeutral()
            return
        }
        val degrees = motion.snapTurn(turn)
        if (degrees != 0) {
            scene.updateViewOrigin(0f, degrees.toFloat())
            return
        }
        if (side == 0 && ahead == 0) return
        // Use the scene origin for translation. The viewer pose also includes
        // physical head motion, which must not accumulate on every frame.
        val origin = scene.getViewOrigin()
        val forward = scene.getViewerPose().forward()
        val seconds = (now - prev) / 1_000_000_000f
        if (motion.step(origin.x, origin.z, forward.x, forward.z, side, ahead, seconds)) {
            scene.setViewOrigin(motion.nextX, origin.y, motion.nextZ)
        }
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
