package net.kdt.pojavlaunch.fragments;

import static com.movtery.zalithlauncher.event.single.RefreshVersionsEvent.MODE.END;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.movtery.anim.AnimPlayer;
import com.movtery.anim.animations.Animations;
import com.movtery.zalithlauncher.InfoCenter;
import com.movtery.zalithlauncher.R;
import com.movtery.zalithlauncher.databinding.FragmentLauncherBinding;
import com.movtery.zalithlauncher.event.single.AccountUpdateEvent;
import com.movtery.zalithlauncher.event.single.LaunchGameEvent;
import com.movtery.zalithlauncher.event.single.MinecraftNewsEvent;
import com.movtery.zalithlauncher.event.single.RefreshVersionsEvent;
import com.movtery.zalithlauncher.feature.accounts.AccountUtils;
import com.movtery.zalithlauncher.feature.accounts.AccountsManager;
import com.movtery.zalithlauncher.feature.log.Logging;
import com.movtery.zalithlauncher.feature.news.MinecraftNews;
import com.movtery.zalithlauncher.feature.news.MinecraftNewsItem;
import com.movtery.zalithlauncher.feature.version.Version;
import com.movtery.zalithlauncher.feature.version.utils.VersionIconUtils;
import com.movtery.zalithlauncher.feature.version.VersionInfo;
import com.movtery.zalithlauncher.feature.version.VersionsManager;
import com.movtery.zalithlauncher.task.Task;
import com.movtery.zalithlauncher.task.TaskExecutors;
import com.movtery.zalithlauncher.ui.fragment.AboutFragment;
import com.movtery.zalithlauncher.ui.fragment.AccountFragment;
import com.movtery.zalithlauncher.ui.fragment.ControlButtonFragment;
import com.movtery.zalithlauncher.ui.fragment.DownloadFragment;
import com.movtery.zalithlauncher.ui.fragment.FilesFragment;
import com.movtery.zalithlauncher.ui.fragment.FragmentWithAnim;
import com.movtery.zalithlauncher.ui.fragment.ModsFragment;
import com.movtery.zalithlauncher.ui.fragment.SettingsFragment;
import com.movtery.zalithlauncher.ui.fragment.VersionManagerFragment;
import com.movtery.zalithlauncher.ui.fragment.VersionsListFragment;
import com.movtery.zalithlauncher.utils.path.PathManager;
import com.movtery.zalithlauncher.utils.skin.SkinLoader;
import com.movtery.zalithlauncher.utils.ZHTools;
import com.movtery.zalithlauncher.utils.anim.ViewAnimUtils;

import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.contracts.OpenDocumentWithExtension;
import net.kdt.pojavlaunch.multirt.MultiRTConfigDialog;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.io.File;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainMenuFragment extends FragmentWithAnim {
    public static final String TAG = "MainMenuFragment";
    private static final String DOWNLOAD_PAGE = "download_page";
    private FragmentLauncherBinding binding;
    private final AtomicBoolean newsLoading = new AtomicBoolean();
    private List<MinecraftNewsItem> newsItems = MinecraftNews.INSTANCE.cached();
    private final ActivityResultLauncher<Object> runtimeInstaller = registerForActivityResult(
        new OpenDocumentWithExtension("xz"), uris -> {
            if (uris != null && !uris.isEmpty()) Tools.installRuntimeFromUri(requireContext(), uris.get(0));
        });

    public MainMenuFragment() {
        super(R.layout.fragment_launcher);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLauncherBinding.inflate(getLayoutInflater());
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding.aboutText.setText(InfoCenter.replaceName(requireActivity(), R.string.about_tab));
        binding.aboutText.setOnClickListener(v -> open(AboutFragment.class, AboutFragment.TAG, null));
        binding.accountHome.getRoot().setOnClickListener(v -> open(AccountFragment.class, AccountFragment.TAG, null));
        binding.accountHome.accountChange.setOnClickListener(v -> open(AccountFragment.class, AccountFragment.TAG, null));
        binding.quickRuntimeButton.setOnClickListener(v -> showRuntimeManager());
        binding.quickModsButton.setOnClickListener(v -> openMods());
        binding.quickFilesButton.setOnClickListener(v -> openFiles());
        binding.quickSettingsButton.setOnClickListener(v -> open(SettingsFragment.class, SettingsFragment.TAG, null));

        binding.navHome.setOnClickListener(v -> binding.launcherMenu.smoothScrollTo(0, 0));
        binding.navMinecraft.setOnClickListener(v -> openVersions());
        binding.navMods.setOnClickListener(v -> openMods());
        binding.navTextures.setOnClickListener(v -> openTextures());
        binding.navSettings.setOnClickListener(v -> open(SettingsFragment.class, SettingsFragment.TAG, null));
        binding.navAbout.setOnClickListener(v -> open(AboutFragment.class, AboutFragment.TAG, null));

        binding.version.setOnClickListener(v -> openVersions());
        binding.loaderStatus.setOnClickListener(v -> openVersions());
        binding.managerProfileButton.setOnClickListener(v -> {
            if (guardVersionManager()) open(VersionManagerFragment.class, VersionManagerFragment.TAG, null);
        });
        binding.playButton.setAllCaps(true);
        binding.playButton.setOnClickListener(v -> EventBus.getDefault().post(new LaunchGameEvent()));

        binding.installJarButton.setOnClickListener(v -> runInstallerWithConfirmation(false));
        binding.installJarButton.setOnLongClickListener(v -> {
            runInstallerWithConfirmation(true);
            return true;
        });
        binding.shareLogsButton.setOnClickListener(v -> ZHTools.shareLogs(requireActivity()));

        binding.newsCard.setOnClickListener(v -> showNews());
        binding.newsOpen.setOnClickListener(v -> showNews());

        refreshAccount();
        refreshCurrentVersion();
        renderCachedNews();
        loadNews();
    }

    private void open(Class<? extends androidx.fragment.app.Fragment> target, String tag, Bundle args) {
        ZHTools.swapFragmentWithAnim(this, target, tag, args);
    }

    private void openVersions() {
        if (isTaskRunning()) {
            ViewAnimUtils.setViewAnim(binding.navMinecraft, Animations.Shake);
            TaskExecutors.runInUIThread(() -> Toast.makeText(requireContext(), R.string.version_manager_task_in_progress, Toast.LENGTH_SHORT).show());
        } else open(VersionsListFragment.class, VersionsListFragment.TAG, null);
    }

    private boolean guardVersionManager() {
        if (!isTaskRunning()) return true;
        ViewAnimUtils.setViewAnim(binding.managerProfileButton, Animations.Shake);
        TaskExecutors.runInUIThread(() -> Toast.makeText(requireContext(), R.string.version_manager_task_in_progress, Toast.LENGTH_SHORT).show());
        return false;
    }

    private void openMods() {
        Version version = VersionsManager.INSTANCE.getCurrentVersion();
        if (version == null) {
            Toast.makeText(requireContext(), R.string.error_no_version, Toast.LENGTH_LONG).show();
            openVersions();
            return;
        }
        File mods = new File(version.getGameDir(), "mods");
        if (!mods.exists()) mods.mkdirs();
        Bundle args = new Bundle();
        args.putString(ModsFragment.BUNDLE_ROOT_PATH, mods.getAbsolutePath());
        open(ModsFragment.class, ModsFragment.TAG, args);
    }

    private void openFiles() {
        Version version = VersionsManager.INSTANCE.getCurrentVersion();
        File dir = version == null ? new File(PathManager.DIR_GAME_HOME) : version.getGameDir();
        if (!dir.exists()) dir.mkdirs();
        Bundle args = new Bundle();
        args.putString(FilesFragment.BUNDLE_LIST_PATH, dir.getAbsolutePath());
        open(FilesFragment.class, FilesFragment.TAG, args);
    }

    private void openTextures() {
        Bundle args = new Bundle();
        args.putInt(DOWNLOAD_PAGE, 2); // Resource packs, using the existing downloader.
        open(DownloadFragment.class, DownloadFragment.TAG, args);
    }

    private void showRuntimeManager() {
        if (isTaskRunning()) {
            Toast.makeText(requireContext(), R.string.tasks_ongoing, Toast.LENGTH_LONG).show();
            return;
        }
        MultiRTConfigDialog runtimeDialog = new MultiRTConfigDialog();
        runtimeDialog.prepare(requireActivity(), runtimeInstaller);
        runtimeDialog.show();
    }

    private void updateReadyStatus() {
        boolean ready = VersionsManager.INSTANCE.getCurrentVersion() != null && AccountsManager.INSTANCE.getCurrentAccount() != null;
        binding.vortexSystemOnline.setText(ready ? R.string.vortex_ready : R.string.vortex_setup_required);
    }

    private void refreshCurrentVersion() {
        updateReadyStatus();
        Version version = VersionsManager.INSTANCE.getCurrentVersion();
        boolean available = version != null;
        binding.playButton.setEnabled(available);
        binding.playButton.setAlpha(available ? 1f : 0.55f);
        binding.managerProfileButton.setVisibility(available ? View.VISIBLE : View.GONE);
        if (!available) {
            binding.versionName.setText(R.string.version_no_versions);
            binding.versionInfo.setVisibility(View.GONE);
            binding.loaderStatus.setText(R.string.vortex_vanilla);
            binding.versionIcon.setImageDrawable(ContextCompat.getDrawable(requireContext(), R.drawable.ic_minecraft));
            return;
        }
        binding.versionName.setText(version.getVersionName());
        VersionInfo versionInfo = version.getVersionInfo();
        if (versionInfo != null) {
            binding.versionInfo.setText(versionInfo.getInfoString());
            binding.versionInfo.setVisibility(View.VISIBLE);
            boolean fabric = false;
            if (versionInfo.getLoaderInfo() != null) {
                for (VersionInfo.LoaderInfo loader : versionInfo.getLoaderInfo()) {
                    if ("Fabric".equalsIgnoreCase(loader.getName())) { fabric = true; break; }
                }
            }
            binding.loaderStatus.setText(fabric ? R.string.vortex_fabric : R.string.vortex_vanilla);
        } else {
            binding.versionInfo.setVisibility(View.GONE);
            binding.loaderStatus.setText(R.string.vortex_vanilla);
        }
        new VersionIconUtils(version).start(binding.versionIcon);
    }

    private void refreshAccount() {
        updateReadyStatus();
        binding.accountHome.getRoot().setOnClickListener(v -> open(AccountFragment.class, AccountFragment.TAG, null));
        binding.accountHome.accountChange.setOnClickListener(v -> open(AccountFragment.class, AccountFragment.TAG, null));
        if (AccountsManager.INSTANCE.getCurrentAccount() == null) {
            binding.accountHome.userIcon.setImageDrawable(ContextCompat.getDrawable(requireContext(), R.drawable.ic_add));
            binding.accountHome.userName.setText(R.string.account_add);
            binding.accountHome.accountType.setVisibility(View.GONE);
            return;
        }
        try {
            binding.accountHome.userIcon.setImageDrawable(SkinLoader.getAvatarDrawable(requireContext(),
                AccountsManager.INSTANCE.getCurrentAccount(), (int) Tools.dpToPx(44)));
        } catch (Exception e) {
            Logging.e("MainMenuFragment", "Unable to load account avatar", e);
        }
        binding.accountHome.userName.setText(AccountsManager.INSTANCE.getCurrentAccount().username);
        binding.accountHome.accountType.setText(AccountUtils.Companion.getAccountTypeName(requireContext(), AccountsManager.INSTANCE.getCurrentAccount()));
        binding.accountHome.accountType.setVisibility(View.VISIBLE);
    }

    @Subscribe()
    public void event(RefreshVersionsEvent event) {
        if (event.getMode() == END && binding != null) TaskExecutors.runInUIThread(this::refreshCurrentVersion);
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void event(AccountUpdateEvent event) {
        if (binding != null) refreshAccount();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void event(MinecraftNewsEvent event) {
        if (binding == null) return;
        newsLoading.set(false);
        if (event.getSuccess() && !event.getItems().isEmpty()) {
            newsItems = event.getItems();
            binding.newsTitle.setText(newsItems.get(0).getTitle());
            binding.newsSummary.setText(newsItems.get(0).getSummary());
            binding.newsDate.setText(newsItems.get(0).getDate());
        } else {
            binding.newsTitle.setText(R.string.vortex_news_unavailable);
            binding.newsSummary.setText("");
            binding.newsDate.setText("");
        }
    }

    private void renderCachedNews() {
        if (newsItems.isEmpty()) return;
        MinecraftNewsItem first = newsItems.get(0);
        binding.newsTitle.setText(first.getTitle());
        binding.newsSummary.setText(first.getSummary());
        binding.newsDate.setText(first.getDate());
    }

    private void loadNews() {
        if (!newsLoading.compareAndSet(false, true)) return;
        Task.runTask(() -> {
            List<MinecraftNewsItem> items = MinecraftNews.INSTANCE.refresh();
            EventBus.getDefault().post(new MinecraftNewsEvent(items, !items.isEmpty()));
            return null;
        }).execute();
    }

    private void showNews() {
        loadNews();
        if (newsItems.isEmpty()) return;
        String[] titles = new String[newsItems.size()];
        for (int i = 0; i < titles.length; i++) titles[i] = newsItems.get(i).getTitle();
        new AlertDialog.Builder(requireContext(), R.style.CustomAlertDialogTheme)
            .setTitle(R.string.vortex_news)
            .setSingleChoiceItems(titles, 0, (dialog, which) -> {
                MinecraftNewsItem item = newsItems.get(which);
                dialog.dismiss();
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(item.getUrl())));
                } catch (Exception e) {
                    Tools.showError(requireContext(), e);
                }
            }).setNegativeButton(android.R.string.cancel, null).show();
    }

    @Override
    public void onStart() {
        super.onStart();
        EventBus.getDefault().register(this);
        if (binding != null) refreshAccount();
    }

    @Override
    public void onStop() {
        super.onStop();
        EventBus.getDefault().unregister(this);
    }

    private void runInstallerWithConfirmation(boolean isCustomArgs) {
        if (ProgressKeeper.getTaskCount() == 0) Tools.installMod(requireActivity(), isCustomArgs);
        else Toast.makeText(requireContext(), R.string.tasks_ongoing, Toast.LENGTH_LONG).show();
    }

    @Override
    public void slideIn(AnimPlayer animPlayer) {
        animPlayer.apply(new AnimPlayer.Entry(binding.launcherMenu, Animations.BounceInDown))
            .apply(new AnimPlayer.Entry(binding.playLayout, Animations.BounceInUp));
    }

    @Override
    public void slideOut(AnimPlayer animPlayer) {
        animPlayer.apply(new AnimPlayer.Entry(binding.launcherMenu, Animations.FadeOutUp))
            .apply(new AnimPlayer.Entry(binding.playLayout, Animations.FadeOutDown));
    }
}
