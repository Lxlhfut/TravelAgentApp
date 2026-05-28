package com.example.travelagent.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.travelagent.FavoritesManager;
import com.example.travelagent.R;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class FavoriteAdapter extends RecyclerView.Adapter<FavoriteAdapter.ViewHolder> {

    private List<FavoritesManager.FavoriteItem> items;
    private OnItemActionListener listener;

    public interface OnItemActionListener {
        void onItemClick(int position);
        void onItemDelete(int position);
    }

    public FavoriteAdapter(List<FavoritesManager.FavoriteItem> items, OnItemActionListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_favorite, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FavoritesManager.FavoriteItem item = items.get(position);
        holder.tvTitle.setText(item.destination + " · " + item.days + "天");
        if (item.timestamp > 0) {
            String dateStr = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    .format(new Date(item.timestamp));
            holder.tvDate.setText("收藏时间：" + dateStr);
        } else {
            holder.tvDate.setText(item.date);
        }
        String preview = "";
        try {
            org.json.JSONObject json = new org.json.JSONObject(item.planJson);
            String rawText = json.optString("raw_text", "");
            if (!rawText.isEmpty()) {
                preview = rawText.substring(0, Math.min(rawText.length(), 80)) + "...";
            } else {
                preview = "结构化行程";
            }
        } catch (Exception e) {
            preview = "行程数据";
        }
        holder.tvPreview.setText(preview);

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onItemDelete(holder.getAdapterPosition());
        });
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(holder.getAdapterPosition());
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDate, tvPreview;
        ImageButton btnDelete;
        ViewHolder(View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_favorite_title);
            tvDate = itemView.findViewById(R.id.tv_favorite_date);
            tvPreview = itemView.findViewById(R.id.tv_favorite_preview);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }
}