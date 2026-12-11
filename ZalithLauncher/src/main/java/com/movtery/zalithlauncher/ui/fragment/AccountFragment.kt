package com.movtery.zalithlauncher.ui.fragment

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.view.animation.LayoutAnimationController
import android.widget.EditText
import android.widget.PopupWindow
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.viewbinding.ViewBinding
import com.angcyo.tablayout.DslTabLayout
import com.movtery.anim.AnimPlayer
import com.movtery.anim.animations.Animations
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.databinding.FragmentAccountBinding
import com.movtery.zalithlauncher.databinding.ItemOtherServerBinding
import com.movtery.zalithlauncher.databinding.ViewAddOtherServerBinding
import com.movtery.zalithlauncher.databinding.ViewSingleActionPopupBinding
import com.movtery.zalithlauncher.event.single.AccountUpdateEvent
import com.movtery.zalithlauncher.event.value.LocalLoginEvent
import com.movtery.zalithlauncher.event.value.OtherLoginEvent
import com.movtery.zalithlauncher.feature.accounts.AccountUtils
import com.movtery.zalithlauncher.feature.accounts.AccountsManager
import com.movtery.zalithlauncher.feature.accounts.LocalAccountUtils
import com.movtery.zalithlauncher.feature.accounts.LocalAccountUtils.CheckResultListener
import com.movtery.zalithlauncher.feature.accounts.LocalAccountUtils.Companion.checkUsageAllowed
import com.movtery.zalithlauncher.feature.accounts.LocalAccountUtils.Companion.openDialog
import com.movtery.zalithlauncher.feature.accounts.OtherLoginHelper
import com.movtery.zalithlauncher.feature.log.Logging
import com.movtery.zalithlauncher.feature.login.OtherLoginApi
import com.movtery.zalithlauncher.feature.login.Servers
import com.movtery.zalithlauncher.feature.login.Servers.Server
import com.movtery.zalithlauncher.setting.AllSettings
import com.movtery.zalithlauncher.task.Task
import com.movtery.zalithlauncher.task.TaskExecutors
import com.movtery.zalithlauncher.ui.dialog.EditTextDialog
import com.movtery.zalithlauncher.ui.dialog.OtherLoginDialog
import com.movtery.zalithlauncher.ui.dialog.TipDialog
import com.movtery.zalithlauncher.ui.layout.AnimRelativeLayout
import com.movtery.zalithlauncher.ui.subassembly.account.AccountAdapter
import com.movtery.zalithlauncher.ui.subassembly.account.AccountAdapter.AccountUpdateListener
import com.movtery.zalithlauncher.ui.subassembly.account.AccountViewWrapper
import com.movtery.zalithlauncher.ui.subassembly.account.SelectAccountListener
import com.movtery.zalithlauncher.utils.ZHTools
import com.movtery.zalithlauncher.utils.http.NetworkUtils
import com.movtery.zalithlauncher.utils.path.PathManager
import com.movtery.zalithlauncher.utils.stringutils.StringUtils
import net.kdt.pojavlaunch.Tools
import net.kdt.pojavlaunch.contracts.OpenDocumentWithExtension
import net.kdt.pojavlaunch.fragments.MicrosoftLoginFragment
import net.kdt.pojavlaunch.value.MinecraftAccount
import org.apache.commons.io.FileUtils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.regex.Pattern


class AccountFragment : FragmentWithAnim(R.layout.fragment_account), View.OnClickListener {
    companion object {
        const val TAG = "AccountFragment"
    }

    private lateinit var binding: FragmentAccountBinding
    private lateinit var mAccountViewWrapper: AccountViewWrapper
    private val mAccountsData: MutableList<MinecraftAccount> = AccountsManager.allAccounts.toMutableList()
    private val mAccountAdapter = AccountAdapter(mAccountsData)

    private val selectAccountListener = object : SelectAccountListener {
        override fun onSelect(account: MinecraftAccount) {
            if (!isTaskRunning()) {
                AccountsManager.currentAccount = account
            } else {
                TaskExecutors.runInUIThread {
                    Toast.makeText(
                        requireActivity(),
                        R.string.tasks_ongoing,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private val mServerActionPopupWindow: PopupWindow = PopupWindow().apply {
        isFocusable = true
        isOutsideTouchable = true
    }

    private val mLocalNamePattern = Pattern.compile("[^a-zA-Z0-9_]")
    private var mOtherServerConfig: Servers? = null
    private val mOtherServerConfigFile = File(PathManager.DIR_GAME_HOME, "servers.json")
    private val mOtherServerList: MutableList<Server> = ArrayList()
    private val mOtherServerViewList: MutableList<View> = ArrayList()

    private lateinit var mProgressDialog: AlertDialog
    private lateinit var skinPickerLauncher: ActivityResultLauncher<Any>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        skinPickerLauncher = registerForActivityResult(OpenDocumentWithExtension("png", false)) { uris: List<Uri>? ->
            uris?.firstOrNull()?.let { importPlayerSkin(it) }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentAccountBinding.inflate(layoutInflater)
        mAccountViewWrapper = AccountViewWrapper(binding = binding.viewAccount)
        mProgressDialog = ZHTools.createTaskRunningDialog(binding.root.context)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val context = requireActivity()

        mAccountAdapter.setAccountUpdateListener(object : AccountUpdateListener {
            override fun onViewClick(account: MinecraftAccount) {
                selectAccountListener.onSelect(account)
            }

            override fun onRefresh(account: MinecraftAccount) {
                if (!isTaskRunning()) {
                    if (!NetworkUtils.isNetworkAvailable(context)) {
                        Toast.makeText(context, R.string.account_login_no_network, Toast.LENGTH_SHORT).show()
                        return
                    }
                    AccountsManager.performLogin(context, account)
                } else {
                    Toast.makeText(context, R.string.tasks_ongoing, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onDelete(account: MinecraftAccount) {
                TipDialog.Builder(context)
                    .setTitle(R.string.generic_warning)
                    .setMessage(R.string.account_remove)
                    .setConfirm(R.string.generic_delete)
                    .setWarning()
                    .setConfirmClickListener {
                        val accountFile =
                            File(PathManager.DIR_ACCOUNT_NEW, account.uniqueUUID)
                        val userSkinFile =
                            File(PathManager.DIR_USER_SKIN, account.uniqueUUID + ".png")
                        if (accountFile.exists()) FileUtils.deleteQuietly(accountFile)
                        if (userSkinFile.exists()) FileUtils.deleteQuietly(userSkinFile)
                        reloadAccounts()
                    }.showDialog()
            }
        })

        binding.apply {
            accountsRecycler.layoutManager = LinearLayoutManager(context)
            accountsRecycler.setLayoutAnimation(
                LayoutAnimationController(
                    AnimationUtils.loadAnimation(
                        context,
                        R.anim.fade_downwards
                    )
                )
            )
            accountsRecycler.adapter = mAccountAdapter

            accountTypeTab.observeIndexChange { _, toIndex, _, fromUser ->
                fun nonMicrosoftLogin(message: Int, login: () -> Unit) {
                    checkUsageAllowed(object : CheckResultListener {
                        override fun onUsageAllowed() {
                            login()
                        }

                        override fun onUsageDenied() {
                            if (!AllSettings.localAccountReminders.getValue()) {
                                login()
                            } else {
                                openDialog(
                                    context,
                                    TipDialog.OnConfirmClickListener { checked ->
                                        LocalAccountUtils.saveReminders(checked)
                                        login()
                                    },
                                    getString(message) + getString(
                                        R.string.account_purchase_minecraft_account_tip
                                    ),
                                    R.string.account_no_microsoft_account_continue
                                )
                            }
                        }
                    })
                }

                if (fromUser) { //需要判断是否为用户手动点击的，否则会一直进入微软登录界面
                    when (toIndex) {
                        //微软账户
                        0 -> ZHTools.swapFragmentWithAnim(
                            this@AccountFragment,
                            MicrosoftLoginFragment::class.java,
                            MicrosoftLoginFragment.TAG,
                            null
                        )
                        //离线账户
                        1 -> {
                            nonMicrosoftLogin(
                                R.string.account_no_microsoft_account_local
                            ) { localLogin() }
                        }
                        //外置账户
                        else -> {
                            nonMicrosoftLogin(
                                R.string.account_no_microsoft_account_other
                            ) { otherLogin(toIndex - 2) /* Server索引需要从0开始 */ }
                        }
                    }
                }
            }

            addServer.setOnClickListener(this@AccountFragment)
            returnButton.setOnClickListener(this@AccountFragment)
            changeSkinButton.setOnClickListener {
                if (AccountsManager.currentAccount == null) {
                    Toast.makeText(context, R.string.account_skin_no_account, Toast.LENGTH_SHORT).show()
                } else {
                    skinPickerLauncher.launch("png")
                }
            }
            resetSkinButton.setOnClickListener { resetPlayerSkin() }
            skinVerdant.setOnClickListener { selectBuiltInSkin("verdant", getString(R.string.vortex_skin_verdant)) }
            skinObsidian.setOnClickListener { selectBuiltInSkin("obsidian", getString(R.string.vortex_skin_obsidian)) }
            skinEmber.setOnClickListener { selectBuiltInSkin("ember", getString(R.string.vortex_skin_ember)) }
            skinFrost.setOnClickListener { selectBuiltInSkin("frost", getString(R.string.vortex_skin_frost)) }
            skinAmethyst.setOnClickListener { selectBuiltInSkin("amethyst", getString(R.string.vortex_skin_amethyst)) }
        }

        reloadAccounts()
        refreshOtherServer()
    }

    private fun importPlayerSkin(uri: Uri) {
        val account = AccountsManager.currentAccount ?: return
        val context = requireContext()
        val dialog = ZHTools.createTaskRunningDialog(context)
        Task.runTask {
            val tempSkin = File(context.cacheDir, "vortex_skin_import.png")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempSkin).use { output -> input.copyTo(output) }
            } ?: throw IOException("Unable to open the selected skin")

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tempSkin.absolutePath, bounds)
            if (!isValidMinecraftSkin(bounds.outWidth, bounds.outHeight)) {
                throw IllegalArgumentException(context.getString(R.string.account_skin_invalid))
            }

            val skinDir = PathManager.DIR_USER_SKIN.apply { if (!exists()) mkdirs() }
            tempSkin.copyTo(File(skinDir, account.uniqueUUID + ".png"), overwrite = true)
            account.customSkin = true
            account.save()
            tempSkin.delete()
            syncCustomSkinLoader(account)
        }.ended(TaskExecutors.getAndroidUI()) {
            markSelectedSkin(null)
            refreshSkinUi()
            Toast.makeText(context, R.string.account_skin_imported, Toast.LENGTH_SHORT).show()
        }.onThrowable { e ->
            Logging.e("AccountFragment", "Failed to import player skin", e)
            Tools.showErrorRemote(e)
        }.finallyTask(TaskExecutors.getAndroidUI()) {
            dialog.dismiss()
        }.execute()
    }

    private fun selectBuiltInSkin(skinName: String, displayName: String) {
        val account = AccountsManager.currentAccount
        if (account == null) {
            Toast.makeText(requireContext(), R.string.account_skin_no_account, Toast.LENGTH_SHORT).show()
            return
        }
        val context = requireContext()
        val dialog = ZHTools.createTaskRunningDialog(context)
        Task.runTask {
            val skinDir = PathManager.DIR_USER_SKIN.apply { if (!exists()) mkdirs() }
            val destination = File(skinDir, account.uniqueUUID + ".png")
            context.assets.open("skins/$skinName.png").use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output) }
            }
            account.customSkin = true
            account.save()
            syncCustomSkinLoader(account)
        }.ended(TaskExecutors.getAndroidUI()) {
            markSelectedSkin(skinName)
            refreshSkinUi()
            Toast.makeText(context, getString(R.string.vortex_skin_applied, displayName), Toast.LENGTH_SHORT).show()
        }.onThrowable { e ->
            Logging.e("AccountFragment", "Failed to apply built-in skin", e)
            Tools.showErrorRemote(e)
        }.finallyTask(TaskExecutors.getAndroidUI()) {
            dialog.dismiss()
        }.execute()
    }

    private fun markSelectedSkin(skinName: String?) {
        binding.skinVerdant.isSelected = skinName == "verdant"
        binding.skinObsidian.isSelected = skinName == "obsidian"
        binding.skinEmber.isSelected = skinName == "ember"
        binding.skinFrost.isSelected = skinName == "frost"
        binding.skinAmethyst.isSelected = skinName == "amethyst"
    }

    private fun resetPlayerSkin() {
        val account = AccountsManager.currentAccount
        if (account == null) {
            Toast.makeText(requireContext(), R.string.account_skin_no_account, Toast.LENGTH_SHORT).show()
            return
        }
        val skinFile = File(PathManager.DIR_USER_SKIN, account.uniqueUUID + ".png")
        if (skinFile.exists()) FileUtils.deleteQuietly(skinFile)
        account.customSkin = false
        runCatching { account.save() }.onFailure {
            Logging.e("AccountFragment", "Failed to reset the skin preference", it)
        }
        syncCustomSkinLoader(account)
        markSelectedSkin(null)
        refreshSkinUi()
        Toast.makeText(requireContext(), R.string.account_skin_reset, Toast.LENGTH_SHORT).show()
    }

    /** Keep CustomSkinLoader's local-skin path in sync when that mod is installed. */
    private fun syncCustomSkinLoader(account: MinecraftAccount) {
        val safeName = account.username.replace(Regex("[^A-Za-z0-9_]"), "_")
        val localSkins = File(PathManager.DIR_GAME_HOME, "CustomSkinLoader/LocalSkin/skins")
        val loaderSkin = File(localSkins, "$safeName.png")
        val launcherSkin = File(PathManager.DIR_USER_SKIN, account.uniqueUUID + ".png")
        if (account.customSkin && launcherSkin.exists()) {
            localSkins.mkdirs()
            launcherSkin.copyTo(loaderSkin, overwrite = true)
        } else {
            FileUtils.deleteQuietly(loaderSkin)
        }
    }

    private fun refreshSkinUi() {
        mAccountViewWrapper.refreshAccountInfo()
        mAccountAdapter.notifyDataSetChanged()
        EventBus.getDefault().post(AccountUpdateEvent())
    }

    private fun isValidMinecraftSkin(width: Int, height: Int): Boolean {
        return (width == 64 && height == 64) ||
                (width == 128 && height == 128) ||
                (width == 64 && height == 32) ||
                (width == 128 && height == 64)
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun reloadRecyclerView() {
        this.mAccountsData.clear()
        mAccountsData.addAll(AccountsManager.allAccounts)

        this.mAccountAdapter.notifyDataSetChanged()
        binding.accountsRecycler.scheduleLayoutAnimation()
    }

    private fun reloadAccounts() {
        Task.runTask {
            AccountsManager.reload()
        }.ended(TaskExecutors.getAndroidUI()) {
            reloadRecyclerView()
            mAccountViewWrapper.refreshAccountInfo()
        }.execute()
    }

    private fun SpannableString.spanText(start: Int, end: Int, what: Any) {
        this.setSpan(what, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    private fun localLogin() {
        fun startLogin(name: String) {
            EventBus.getDefault().post(LocalLoginEvent(name.trim()))
        }

        EditTextDialog.Builder(requireActivity())
            .setTitle(R.string.account_login_local_name)
            .setConfirmText(R.string.generic_login)
            .setEmptyErrorText(R.string.account_local_account_empty)
            .setAsRequired()
            .setConfirmListener { editText, _ ->
                val string = editText.text.toString()
                if (string.length <= 2 || string.length > 16 || mLocalNamePattern.matcher(string).find()) {
                    TipDialog.Builder(requireContext())
                        .setTitle(R.string.generic_warning)
                        .setMessage(R.string.account_local_account_invalid)
                        .setWarning()
                        .setTextBeautifier { _, messageText ->
                            val text = messageText.text.toString()
                            val startTag = "[RED;BOLD]"
                            val endTag = "[/RED;BOLD]"

                            val startIndex = text.indexOf(startTag)
                            val endIndex = text.indexOf(endTag)

                            if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
                                val styledText = text.substring(startIndex + startTag.length, endIndex)
                                val plainText = text.replace(startTag, "").replace(endTag, "")
                                val adjustedEndIndex = startIndex + styledText.length

                                val spannableString = SpannableString(plainText)
                                spannableString.spanText(startIndex, adjustedEndIndex, ForegroundColorSpan(requireContext().getColor(R.color.espresso_error)))
                                spannableString.spanText(startIndex, adjustedEndIndex, StyleSpan(Typeface.BOLD))

                                messageText.text = spannableString
                            }
                        }
                        .setCenterMessage(false)
                        .setConfirmClickListener { startLogin(string) }
                        .setCancelable(false)
                        .setConfirmButtonCountdown(3000L)
                        .showDialog()
                } else startLogin(string)

                true
            }.showDialog()
    }

    private fun otherLogin(index: Int) {
        val server = mOtherServerList[index]
        OtherLoginDialog(requireActivity(), server,
            object : OtherLoginHelper.OnLoginListener {
                override fun onLoading() {
                    mProgressDialog.show()
                }

                override fun unLoading() {
                    mProgressDialog.dismiss()
                }

                override fun onSuccess(account: MinecraftAccount) {
                    EventBus.getDefault().post(OtherLoginEvent(account))
                }

                override fun onFailed(error: String) {
                    mProgressDialog.dismiss()

                    TipDialog.Builder(requireActivity())
                        .setTitle(R.string.generic_warning)
                        .setMessage(getString(R.string.other_login_error) + error)
                        .setWarning()
                        .setCancel(android.R.string.copy)
                        .setCancelClickListener {
                            StringUtils.copyText(
                                "error",
                                error,
                                requireActivity()
                            )
                        }
                        .showDialog()
                }
            }).show()
    }

    private fun refreshOtherServer() {
        Task.runTask {
            mOtherServerList.clear()
            if (mOtherServerConfigFile.exists()) {
                runCatching {
                    val serverConfig = Tools.GLOBAL_GSON.fromJson(
                        Tools.read(mOtherServerConfigFile.absolutePath),
                        Servers::class.java
                    )
                    mOtherServerConfig = serverConfig
                    serverConfig.server.forEach { server ->
                        mOtherServerList.add(server)
                    }
                }
            }
        }.ended(TaskExecutors.getAndroidUI()) {
            //将外置服务器添加到账号类别选择栏上
            mOtherServerViewList.forEach { view ->
                binding.accountTypeTab.removeView(view)
            }
            mOtherServerViewList.clear()

            val activity = requireActivity()
            val layoutInflater = activity.layoutInflater

            fun createView(server: Server): AnimRelativeLayout {
                val p8 = Tools.dpToPx(8f).toInt()
                val view = ItemOtherServerBinding.inflate(layoutInflater)
                view.text.text = server.serverName
                view.root.setOnLongClickListener { v ->
                    refreshActionPopupWindow(v, ViewSingleActionPopupBinding.inflate(LayoutInflater.from(activity)).apply {
                        icon.setImageDrawable(
                            ContextCompat.getDrawable(requireActivity(), R.drawable.ic_menu_delete_forever)
                        )
                        text.setText(R.string.generic_delete)
                        text.setOnClickListener {
                            deleteOtherServer(server)
                            mServerActionPopupWindow.dismiss()
                        }
                    })
                    true
                }
                view.root.layoutParams = DslTabLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                return view.root.apply {
                    setPadding(p8, 0, p8, 0)
                }
            }

            mOtherServerList.forEach { server ->
                val view = createView(server)
                mOtherServerViewList.add(view)
                binding.accountTypeTab.addView(view)
            }
        }.execute()
    }

    private fun showServerTypeSelectDialog(stringId: Int, type: Int) {
        EditTextDialog.Builder(requireActivity())
            .setTitle(stringId)
            .setAsRequired()
            .setConfirmListener { editText, _ ->
                addOtherServer(editText, type)
                true
            }.showDialog()
    }

    private fun checkServerConfig() {
        mOtherServerConfig ?: run {
            val servers = Servers()
            servers.server = ArrayList()
            mOtherServerConfig = servers
        }
    }

    private fun addOtherServer(editText: EditText, type: Int) {
        Task.runTask {
            val editString = editText.text.toString()
            val serverUrl =
                if (type == 0) AccountUtils.tryGetFullServerUrl(editString) else editString
            OtherLoginApi.getServeInfo(
                requireActivity(),
                if (type == 0) serverUrl else "https://auth.mc-user.com:233/$serverUrl"
            )?.let { data ->
                val server = Server()
                JSONObject(data).optJSONObject("meta")?.let { meta ->
                    server.serverName = meta.optString("serverName")
                    server.baseUrl = serverUrl
                    if (type == 0) {
                        server.register =
                            meta.optJSONObject("links")?.optString("register") ?: ""
                    } else {
                        server.baseUrl = "https://auth.mc-user.com:233/$serverUrl"
                        server.register = "https://login.mc-user.com:233/$serverUrl"
                    }
                    checkServerConfig()
                    mOtherServerConfig?.server?.apply addServer@{
                        forEach {
                            //确保服务器不重复
                            if (it.baseUrl == server.baseUrl) return@addServer
                        }
                        add(server)
                    }
                    Tools.write(
                        mOtherServerConfigFile.absolutePath,
                        Tools.GLOBAL_GSON.toJson(mOtherServerConfig, Servers::class.java)
                    )
                }
            }
        }.beforeStart(TaskExecutors.getAndroidUI()) {
            mProgressDialog.show()
        }.ended(TaskExecutors.getAndroidUI()) {
            refreshOtherServer()
            mProgressDialog.dismiss()
        }.onThrowable { e ->
            Logging.e("Add Other Server", Tools.printToString(e))
        }.execute()
    }

    private fun deleteOtherServer(server: Server) {
        TipDialog.Builder(requireActivity())
            .setTitle(getString(R.string.account_remove_login_type_title, server.serverName))
            .setMessage(R.string.account_remove_login_type_message)
            .setWarning()
            .setConfirmClickListener {
                checkServerConfig()
                mOtherServerConfig?.server?.remove(server)
                Tools.write(
                    mOtherServerConfigFile.absolutePath,
                    Tools.GLOBAL_GSON.toJson(mOtherServerConfig, Servers::class.java)
                )
                refreshOtherServer()
            }.showDialog()
    }

    private fun refreshActionPopupWindow(anchorView: View, binding: ViewBinding) {
        mServerActionPopupWindow.apply {
            binding.root.measure(0, 0)
            this.contentView = binding.root
            this.width = binding.root.measuredWidth
            this.height = binding.root.measuredHeight
            showAsDropDown(anchorView)
        }
    }

    override fun onStart() {
        super.onStart()
        EventBus.getDefault().register(this)
    }

    override fun onStop() {
        super.onStop()
        EventBus.getDefault().unregister(this)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun event(event: AccountUpdateEvent) {
        mAccountViewWrapper.refreshAccountInfo()
        reloadRecyclerView()
    }

    override fun onClick(v: View) {
        val activity = requireActivity()
        binding.apply {
            when (v) {
                returnButton -> ZHTools.onBackPressed(activity)
                addServer -> {
                    refreshActionPopupWindow(v, ViewAddOtherServerBinding.inflate(LayoutInflater.from(activity)).apply {
                        val onClickListener = View.OnClickListener { v1 ->
                            when(v1) {
                                addOtherServer -> showServerTypeSelectDialog(R.string.other_login_yggdrasil_api, 0)
                                addUniformPass -> showServerTypeSelectDialog(R.string.other_login_32_bit_server, 1)
                            }
                            mServerActionPopupWindow.dismiss()
                        }
                        addOtherServer.setOnClickListener(onClickListener)
                        addUniformPass.setOnClickListener(onClickListener)
                    })
                }
                else -> {}
            }
        }
    }

    override fun slideIn(animPlayer: AnimPlayer) {
        binding.apply {
            animPlayer.apply(AnimPlayer.Entry(operationLayout, Animations.FadeIn))
                .apply(AnimPlayer.Entry(accountTypeLayout, Animations.FadeIn))
                .apply(AnimPlayer.Entry(accountsRecycler, Animations.FadeIn))
        }
    }

    override fun slideOut(animPlayer: AnimPlayer) {
        binding.apply {
            animPlayer.apply(AnimPlayer.Entry(operationLayout, Animations.FadeOutRight))
                .apply(AnimPlayer.Entry(accountTypeLayout, Animations.FadeOutUp))
                .apply(AnimPlayer.Entry(accountsRecycler, Animations.FadeOutDown))
        }
    }
}