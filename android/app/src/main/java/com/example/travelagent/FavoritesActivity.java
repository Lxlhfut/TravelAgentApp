package com.example.travelagent;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.travelagent.adapter.FavoriteAdapter;
import java.util.List;

public class FavoritesActivity extends AppCompatActivity {

    private RecyclerView rvFavorites;
    private Button btnClearAll;
    private FavoritesManager favoritesManager;
    private List<FavoritesManager.FavoriteItem> favoriteItems;
    private FavoriteAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorites);

        rvFavorites = findViewById(R.id.rv_favorites);
        btnClearAll = findViewById(R.id.btn_clear_all);
        favoritesManager = new FavoritesManager(this);

        rvFavorites.setLayoutManager(new LinearLayoutManager(this));
        loadFavorites();

        btnClearAll.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("确认清空")
                    .setMessage("确定要清空所有收藏吗？")
                    .setPositiveButton("确定", (dialog, which) -> {
                        favoritesManager.clearAll();
                        loadFavorites();
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });
    }

    private void loadFavorites() {
        favoriteItems = favoritesManager.getFavorites();
        adapter = new FavoriteAdapter(favoriteItems, new FavoriteAdapter.OnItemActionListener() {
            @Override
            public void onItemClick(int position) {
                FavoritesManager.FavoriteItem item = favoriteItems.get(position);
                Intent intent = new Intent(FavoritesActivity.this, PlanResultActivity.class);
                intent.putExtra("plan_json", item.planJson);
                intent.putExtra("destination", item.destination);
                startActivity(intent);
            }

            @Override
            public void onItemDelete(int position) {
                new AlertDialog.Builder(FavoritesActivity.this)
                        .setTitle("删除收藏")
                        .setMessage("确定删除这条收藏吗？")
                        .setPositiveButton("删除", (dialog, which) -> {
                            favoritesManager.removeFavorite(position);
                            loadFavorites();
                            Toast.makeText(FavoritesActivity.this, "已删除", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        });
        rvFavorites.setAdapter(adapter);
    }
}