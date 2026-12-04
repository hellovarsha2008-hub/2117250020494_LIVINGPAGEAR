package com.livingpage.ar.ui;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.livingpage.ar.R;
import com.livingpage.ar.data.model.AnatomyTopic;
import com.livingpage.ar.data.model.SubStructure;

public class OrganDetailSheet extends BottomSheetDialogFragment {
    private static final String ARG_TOPIC = "arg_topic";
    private AnatomyTopic topic;

    public static OrganDetailSheet newInstance(AnatomyTopic topic) {
        OrganDetailSheet fragment = new OrganDetailSheet();
        Bundle args = new Bundle();
        args.putSerializable(ARG_TOPIC, topic);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            topic = (AnatomyTopic) getArguments().getSerializable(ARG_TOPIC);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_organ_detail, container, false);

        if (topic == null) {
            dismiss();
            return view;
        }

        TextView tvName = view.findViewById(R.id.tvSheetOrganName);
        TextView tvSystem = view.findViewById(R.id.tvSheetSystem);
        TextView tvOverview = view.findViewById(R.id.tvSheetOverview);
        TextView tvFunction = view.findViewById(R.id.tvSheetFunction);
        LinearLayout layoutSubStructures = view.findViewById(R.id.layoutSubStructures);
        LinearLayout layoutFacts = view.findViewById(R.id.layoutFacts);
        ImageButton btnClose = view.findViewById(R.id.btnSheetClose);
        MaterialButton btnDone = view.findViewById(R.id.btnSheetDone);

        tvName.setText(topic.getName());
        tvSystem.setText(topic.getSystem());
        tvOverview.setText(topic.getOverview());
        tvFunction.setText(topic.getPrimaryFunction());

        // Populate Sub-Structures with Simple Hint & Detailed Description
        layoutSubStructures.removeAllViews();
        if (topic.getSubStructures() != null) {
            for (SubStructure sub : topic.getSubStructures()) {
                LinearLayout itemLayout = new LinearLayout(requireContext());
                itemLayout.setOrientation(LinearLayout.VERTICAL);
                itemLayout.setPadding(0, 8, 0, 12);

                // Part Name
                TextView tvPartName = new TextView(requireContext());
                tvPartName.setText("• " + sub.getName());
                tvPartName.setTextSize(14);
                tvPartName.setTextColor(getResources().getColor(R.color.text_primary, null));
                tvPartName.setTypeface(null, Typeface.BOLD);
                itemLayout.addView(tvPartName);

                // Simple Hint
                if (sub.getHint() != null && !sub.getHint().isEmpty()) {
                    TextView tvPartHint = new TextView(requireContext());
                    tvPartHint.setText("  💡 Hint: " + sub.getHint());
                    tvPartHint.setTextSize(12);
                    tvPartHint.setTextColor(getResources().getColor(R.color.kidneys_amber, null));
                    tvPartHint.setTypeface(null, Typeface.ITALIC);
                    tvPartHint.setPadding(0, 2, 0, 4);
                    itemLayout.addView(tvPartHint);
                }

                // Detailed Description / Functioning
                TextView tvPartDesc = new TextView(requireContext());
                tvPartDesc.setText(sub.getDescription());
                tvPartDesc.setTextSize(12);
                tvPartDesc.setTextColor(getResources().getColor(R.color.text_secondary, null));
                tvPartDesc.setLineSpacing(3, 1.0f);
                itemLayout.addView(tvPartDesc);

                layoutSubStructures.addView(itemLayout);
            }
        }

        // Populate Key Facts
        layoutFacts.removeAllViews();
        if (topic.getVitalFacts() != null) {
            for (String fact : topic.getVitalFacts()) {
                TextView factView = new TextView(requireContext());
                factView.setText("✓ " + fact);
                factView.setTextColor(getResources().getColor(R.color.text_secondary, null));
                factView.setTextSize(13);
                factView.setPadding(0, 4, 0, 8);
                layoutFacts.addView(factView);
            }
        }

        btnClose.setOnClickListener(v -> dismiss());
        btnDone.setOnClickListener(v -> dismiss());

        return view;
    }
}
