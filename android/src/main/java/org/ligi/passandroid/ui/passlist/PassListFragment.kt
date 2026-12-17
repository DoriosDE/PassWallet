package org.ligi.passandroid.ui.passlist

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.ligi.passandroid.databinding.PassRecyclerBinding
import org.ligi.passandroid.model.ArchiveState
import org.ligi.passandroid.model.PassStore

class PassListFragment : Fragment() {

    private lateinit var adapter: PassAdapter

    val passStore: PassStore by inject()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val inflate = PassRecyclerBinding.inflate(layoutInflater, container, false)

        adapter = PassAdapter(activity as AppCompatActivity, passStore, ArchiveState.valueOf(arguments?.getString(BUNDLE_KEY_STATE)!!))

        inflate.passRecyclerview.adapter = adapter
        inflate.passRecyclerview.layoutManager = LinearLayoutManager(activity)

        return inflate.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                passStore.changes.collect {
                    refreshPassList()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPassList()
    }

    private fun refreshPassList() {
        adapter.refresh()
    }

    companion object {
        private const val BUNDLE_KEY_STATE = "archive_state"

        fun newInstance(state: ArchiveState) = PassListFragment().apply {
            arguments = bundleOf(BUNDLE_KEY_STATE to state.name)
        }
    }
}
