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
import org.ligi.passandroid.model.PassPages
import org.ligi.passandroid.model.pass.Pass
import org.ligi.passandroid.update.PassUpdater
import org.ligi.passandroid.ui.applyMaterialInsets
import org.ligi.passandroid.ui.passlist.PassListActivity

class PassViewActivity : SinglePassActivity() {
    private lateinit var pagerAdapter: CollectionPagerAdapter
    private lateinit var pages: PassPages.Showing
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

        val initialPages = passStore.groups.pagesFor(currentPass.id) as? PassPages.Showing
        if (initialPages == null) {
            finish()
            return
        }
        pages = initialPages
        pagerAdapter = CollectionPagerAdapter(this, pages.passes)
        viewPager = findViewById(R.id.pager)
        viewPager.adapter = pagerAdapter
        viewPager.currentItem = pages.position
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(pos: Int) {
                pages = pages.at(pos)
                currentPass = pages.current
                updateGroupPositionSubtitle()
            }
        })
    }

    /**
     * Reads the passes again, e.g. after coming back from editing or duplicating: the current pass may have been
     * grouped or ungrouped meanwhile, so the passes to swipe through are worked out anew. Closes the view
     * when the current pass is gone.
     */
    override fun refresh() {
        super.refresh()
        if (!::pagerAdapter.isInitialized) return

        when (val newPages = passStore.groups.pagesFor(currentPass.id)) {
            PassPages.Gone -> finish()
            is PassPages.Showing -> {
                pages = newPages
                currentPass = newPages.current
                pagerAdapter.show(newPages.passes)
                if (viewPager.currentItem != newPages.position) {
                    viewPager.setCurrentItem(newPages.position, false)
                }
                updateGroupPositionSubtitle()
            }
        }
    }

    /**
     * Shows "pass x of y" in the toolbar while swiping through a pass group.
     */
    private fun updateGroupPositionSubtitle() {
        val actionBar = supportActionBar ?: return
        actionBar.subtitle = pages.groupPosition?.let { getString(R.string.pass_group_position, it.number, it.count) }
    }

    inner class CollectionPagerAdapter(
            fa: FragmentActivity,
            private var passes: List<Pass>,
    ) : FragmentStateAdapter(fa) {

        override fun getItemCount(): Int = passes.size

        override fun createFragment(i: Int): Fragment = PassPageFragment.forPass(passes[i])

        // pages are identified by their pass, so they stay right when passes are added, removed or reordered
        override fun getItemId(position: Int): Long = itemIdOf(passes[position])

        override fun containsItem(itemId: Long): Boolean = passes.any { itemIdOf(it) == itemId }

        private fun itemIdOf(pass: Pass): Long = pass.id.hashCode().toLong()

        @SuppressLint("NotifyDataSetChanged") // any pass of the list may have changed
        fun show(passes: List<Pass>) {
            this.passes = passes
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
