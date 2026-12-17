package org.ligi.passandroid.ui.passview

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.WindowManager
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import org.ligi.kaxt.disableRotation
import org.ligi.passandroid.R
import org.ligi.passandroid.model.PassGroupFilter
import org.ligi.passandroid.model.PassStoreProjection
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.update.PassUpdater
import org.ligi.passandroid.ui.applyMaterialInsets
import org.ligi.passandroid.ui.passlist.PassListActivity

class PassViewActivity : SinglePassActivity() {
    private lateinit var pagerAdapter: CollectionPagerAdapter
    private lateinit var viewPager: ViewPager2

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!hasCurrentPass()) {
            return
        }

        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            this.window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        disableRotation()
        setContentView(R.layout.activity_pass_view_base)
        applyMaterialInsets(
            root = findViewById(R.id.pass_view_root),
            appBar = findViewById(R.id.appbar),
            content = findViewById(R.id.pager),
        )

        pagerAdapter = CollectionPagerAdapter(this, projectionFor(currentPass))
        viewPager = findViewById(R.id.pager)
        viewPager.adapter = pagerAdapter
        val initialPosition = pagerAdapter.getPos(currentPass)
        if (initialPosition < 0) {
            finish()
            return
        }
        viewPager.currentItem = initialPosition
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(pos: Int) {
                currentPass = pagerAdapter.getPassOrNull(pos) ?: return
                updateGroupPositionSubtitle()
            }
        })
    }

    /**
     * The passes to swipe through while looking at [pass]: those of its list (active or archive) and,
     * with grouping, only those of its group - or only the ungrouped ones.
     */
    private fun projectionFor(pass: Pass): PassStoreProjection {
        val state = passStore.archive.stateOf(pass)
        val groupFilter = if (settings.isGroupingEnabled()) {
            PassGroupFilter.forPass(pass, passStore.archive.passesIn(state))
        } else {
            PassGroupFilter.All
        }
        return PassStoreProjection(passStore, state, settings.getSortOrder(), groupFilter)
    }

    /**
     * Reads the passes again, e.g. after coming back from editing or duplicating: the current pass may have been
     * grouped or ungrouped meanwhile, so the passes to swipe through are worked out anew. Closes the view
     * when the current pass is gone.
     */
    override fun refresh() {
        super.refresh()
        if (!::pagerAdapter.isInitialized) return

        val pass = passStore.getPass(currentPass.id)
        if (pass == null) {
            finish()
            return
        }
        currentPass = pass
        pagerAdapter.show(projectionFor(pass))

        val position = pagerAdapter.getPos(pass)
        if (position < 0) {
            finish()
            return
        }
        if (viewPager.currentItem != position) {
            viewPager.setCurrentItem(position, false)
        }
        updateGroupPositionSubtitle()
    }

    /**
     * Shows "pass x of y" in the toolbar while looking at a group of passes.
     */
    private fun updateGroupPositionSubtitle() {
        val actionBar = supportActionBar ?: return
        val position = pagerAdapter.getPos(currentPass)
        actionBar.subtitle = if (pagerAdapter.isGroup && position >= 0) {
            getString(R.string.pass_group_position, position + 1, pagerAdapter.itemCount)
        } else {
            null
        }
    }

    inner class CollectionPagerAdapter(
            fa: FragmentActivity,
            private var passStoreProjection: PassStoreProjection
    ) : FragmentStateAdapter(fa) {

        override fun getItemCount(): Int = passStoreProjection.passList.size

        val isGroup: Boolean
            get() = passStoreProjection.groupFilter is PassGroupFilter.OnlyGroup && itemCount > 1

        override fun createFragment(i: Int): Fragment = PassPageFragment.forPass(passStoreProjection.passList[i])

        // pages are identified by their pass, so they stay right when passes are added, removed or reordered
        override fun getItemId(position: Int): Long = itemIdOf(passStoreProjection.passList[position])

        override fun containsItem(itemId: Long): Boolean = passStoreProjection.passList.any { itemIdOf(it) == itemId }

        private fun itemIdOf(pass: Pass): Long = pass.id.hashCode().toLong()

        fun getPassOrNull(i: Int): Pass? = passStoreProjection.passList.getOrNull(i)

        fun getPos(pass: Pass): Int = passStoreProjection.passList.indexOfFirst { it.id == pass.id }

        @SuppressLint("NotifyDataSetChanged") // any pass of the list may have changed
        fun show(projection: PassStoreProjection) {
            passStoreProjection = projection
            notifyDataSetChanged()
        }
    }

    override fun onResumeFragments() {
        super.onResumeFragments()

        setSupportActionBar(findViewById(R.id.toolbar))

        configureActionBar()
        refresh()
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.findItem(R.id.menu_update).isVisible = PassUpdater.canUpdate(currentPass)
        menu.findItem(R.id.install_shortcut).isVisible = ShortcutManagerCompat.isRequestPinShortcutSupported(this)
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.update, menu)
        menuInflater.inflate(R.menu.shortcut, menu)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem) = when (item.itemId) {
        android.R.id.home -> {
            // opened from a list (active passes or archive): just go back there; otherwise (e.g. shortcut) open the list
            if (isTaskRoot) {
                startActivity(Intent(this, PassListActivity::class.java))
            }
            finish()
            true
        }

        else -> super.onOptionsItemSelected(item)
    }
}
