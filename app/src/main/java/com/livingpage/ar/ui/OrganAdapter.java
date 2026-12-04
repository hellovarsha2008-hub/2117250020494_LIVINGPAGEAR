package com.livingpage.ar.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.livingpage.ar.R;
import com.livingpage.ar.data.model.AnatomyTopic;

import java.util.List;

public class OrganAdapter extends RecyclerView.Adapter<OrganAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onViewDetails(AnatomyTopic topic);
        void onQuickScan(AnatomyTopic topic);
    }

    private final List<AnatomyTopic> items;
    private final OnItemClickListener listener;

    public OrganAdapter(List<AnatomyTopic> items, OnItemClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_organ_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AnatomyTopic item = items.get(position);
        holder.tvOrganName.setText(item.getName());
        holder.tvSystemName.setText(item.getSystem());
        holder.tvOverview.setText(item.getOverview());
        holder.tvTargetId.setText("Target: " + item.getImageFileName());

        holder.btnViewDetails.setOnClickListener(v -> {
            if (listener != null) listener.onViewDetails(item);
        });

        holder.btnQuickScan.setOnClickListener(v -> {
            if (listener != null) listener.onQuickScan(item);
        });
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrganName;
        TextView tvSystemName;
        TextView tvOverview;
        TextView tvTargetId;
        MaterialButton btnViewDetails;
        MaterialButton btnQuickScan;
        View viewSystemIndicator;

        ViewHolder(View itemView) {
            super(itemView);
            tvOrganName = itemView.findViewById(R.id.tvOrganName);
            tvSystemName = itemView.findViewById(R.id.tvSystemName);
            tvOverview = itemView.findViewById(R.id.tvOverview);
            tvTargetId = itemView.findViewById(R.id.tvTargetId);
            btnViewDetails = itemView.findViewById(R.id.btnViewDetails);
            btnQuickScan = itemView.findViewById(R.id.btnQuickScan);
            viewSystemIndicator = itemView.findViewById(R.id.viewSystemIndicator);
        }
    }
}
