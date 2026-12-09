package com.movtery.zalithlauncher.ui.fragment.about

import android.annotation.SuppressLint
import android.content.res.Resources
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.viewpager2.widget.ViewPager2
import com.movtery.zalithlauncher.InfoCenter
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.databinding.FragmentAboutInfoPageBinding
import com.movtery.zalithlauncher.ui.subassembly.about.AboutItemBean
import com.movtery.zalithlauncher.ui.subassembly.about.AboutItemBean.AboutItemButtonBean
import com.movtery.zalithlauncher.ui.subassembly.about.AboutRecyclerAdapter
import com.movtery.zalithlauncher.utils.ZHTools
import com.movtery.zalithlauncher.utils.path.UrlManager

class AboutInfoPageFragment() : Fragment(R.layout.fragment_about_info_page) {
    private lateinit var binding: FragmentAboutInfoPageBinding
    private val mAboutData: MutableList<AboutItemBean> = ArrayList()
    private var parentPager2: ViewPager2? = null

    constructor(parentPager: ViewPager2) : this() {
        this.parentPager2 = parentPager
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentAboutInfoPageBinding.inflate(layoutInflater)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        loadAboutData(requireContext().resources)

        binding.apply {
            dec1.text = InfoCenter.replaceName(requireContext(), R.string.about_dec1)
            dec2.text = InfoCenter.replaceName(requireContext(), R.string.about_dec2)
            dec3.text = InfoCenter.replaceName(requireContext(), R.string.about_dec3)

            githubButton.setOnClickListener { ZHTools.openLink(requireActivity(), UrlManager.URL_HOME) }
            licenseButton.setOnClickListener {
                ZHTools.openLink(requireActivity(), "https://www.gnu.org/licenses/gpl-3.0.html")
            }
            qqGroupButton.visibility = View.GONE
            discordButton.visibility = View.GONE

            aboutRecycler.apply {
                layoutManager = LinearLayoutManager(requireContext())
                adapter = AboutRecyclerAdapter(mAboutData)
            }
            sponsor.setOnClickListener { parentPager2?.currentItem = 1 }
        }
    }

    @SuppressLint("UseCompatLoadingForDrawables")
    private fun loadAboutData(resources: Resources) {
        mAboutData.clear()
        val repositoryButton = {
            AboutItemButtonBean(
                requireActivity(),
                getString(R.string.about_access_link),
                UrlManager.URL_HOME
            )
        }

        mAboutData.add(
            AboutItemBean(
                resources.getDrawable(R.drawable.ic_vortex_mark, requireContext().theme),
                "VORTEX LAUNCHER",
                getString(R.string.about_vortex_desc),
                repositoryButton()
            )
        )
        mAboutData.add(
            AboutItemBean(
                resources.getDrawable(R.drawable.ic_vortex_mark, requireContext().theme),
                getString(R.string.vortex_select_skin),
                getString(R.string.about_vortex_skins_desc),
                null
            )
        )
        mAboutData.add(
            AboutItemBean(
                resources.getDrawable(R.drawable.ic_vortex_mark, requireContext().theme),
                getString(R.string.vortex_discord_title),
                getString(R.string.about_vortex_discord_desc),
                null
            )
        )
    }
}
