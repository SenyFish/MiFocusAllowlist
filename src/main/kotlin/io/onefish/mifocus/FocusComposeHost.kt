package io.onefish.mifocus

import android.content.Context
import android.util.Log
import android.view.Gravity
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class FocusComposeHost(
    context: Context,
    content: @Composable () -> Unit,
) : FrameLayout(context) {
    private val composeView = ComposeView(context).apply {
        id = generateViewId()
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setContent(content)
    }
    private var owner: HostOwner? = null
    private var recomposer: Recomposer? = null
    private var runner: Job? = null

    init {
        addView(
            composeView,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL),
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()

        // The module and MiSettings can load AndroidX in different class loaders.
        val viewOwner = HostOwner()
        owner = viewOwner
        setViewTreeLifecycleOwner(viewOwner)
        setViewTreeSavedStateRegistryOwner(viewOwner)

        val dispatcher = AndroidUiDispatcher.Main
        val composition = Recomposer(dispatcher)
        recomposer = composition
        composeView.setParentCompositionContext(composition)
        val errorHandler = CoroutineExceptionHandler { _, error ->
            Log.e("MiFocusAllowlist", "倒计时界面渲染失败", error)
        }
        runner = CoroutineScope(dispatcher + errorHandler).launch(start = CoroutineStart.UNDISPATCHED) {
            composition.runRecomposeAndApplyChanges()
        }
    }

    override fun onDetachedFromWindow() {
        composeView.disposeComposition()
        owner?.lifecycle?.currentState = Lifecycle.State.DESTROYED
        recomposer?.cancel()
        runner?.cancel()
        owner = null
        recomposer = null
        runner = null
        super.onDetachedFromWindow()
    }

    private class HostOwner : SavedStateRegistryOwner {
        override val lifecycle = LifecycleRegistry(this)
        private val controller = SavedStateRegistryController.create(this)
        override val savedStateRegistry: SavedStateRegistry
            get() = controller.savedStateRegistry

        init {
            controller.performAttach()
            controller.performRestore(null)
            lifecycle.currentState = Lifecycle.State.RESUMED
        }
    }
}
