package com.getmedbd.ui.components;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import java.util.ArrayList;
import java.util.List;

/**
 * Reusable secondary-tab host container allowing primary bottom-dock sections
 * to group related operational screens cleanly without overflowing primary navigation.
 */
public abstract class PortalSectionHostFragment extends Fragment {

    public interface ChildFactory {
        Fragment create();
    }

    public static class SectionSpec {
        public final String label;
        public final ChildFactory factory;

        public SectionSpec(@NonNull String label, @NonNull ChildFactory factory) {
            this.label = label;
            this.factory = factory;
        }
    }

    private LinearLayout pillHost;
    private FrameLayout childContainer;
    private int selectedIdx = 0;

    @NonNull
    protected abstract List<SectionSpec> getSections();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);

        pillHost = new LinearLayout(requireContext());
        pillHost.setOrientation(LinearLayout.VERTICAL);
        int h = PortalUiHelper.dp(requireContext(), 16);
        pillHost.setPadding(h, PortalUiHelper.dp(requireContext(), 6), h, 0);
        root.addView(pillHost);

        childContainer = new FrameLayout(requireContext());
        childContainer.setId(View.generateViewId());
        root.addView(childContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        if (savedInstanceState != null) {
            selectedIdx = savedInstanceState.getInt("sub_idx", 0);
        }
        renderSubTabs();
        showChild(selectedIdx);
        return root;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("sub_idx", selectedIdx);
    }

    private void renderSubTabs() {
        List<SectionSpec> specs = getSections();
        List<String> labels = new ArrayList<>();
        for (SectionSpec s : specs) labels.add(s.label);
        String current = labels.get(Math.min(selectedIdx, labels.size() - 1));

        pillHost.removeAllViews();
        pillHost.addView(PortalUiHelper.filterRow(requireContext(), labels, current, picked -> {
            int next = labels.indexOf(picked);
            if (next >= 0 && next != selectedIdx) {
                selectedIdx = next;
                renderSubTabs();
                showChild(selectedIdx);
            }
        }));
    }

    private void showChild(int idx) {
        List<SectionSpec> specs = getSections();
        if (specs.isEmpty()) return;
        int safeIdx = Math.min(idx, specs.size() - 1);
        getChildFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(childContainer.getId(), specs.get(safeIdx).factory.create())
                .commit();
    }
}
