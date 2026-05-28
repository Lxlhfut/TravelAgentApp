package com.example.travelagent;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.*;

public class HistoryActivity extends AppCompatActivity {

    private RecyclerView rvHistory;
    private Button btnClearAll;
    private SharedPreferences prefs;
    private List<String> historyList;
    private HistoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        rvHistory = findViewById(R.id.rv_history);
        btnClearAll = findViewById(R.id.btn_clear_all);
        prefs = getSharedPreferences("travel_history", MODE_PRIVATE);

        historyList = loadHistory();

        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HistoryAdapter(historyList, new HistoryAdapter.OnHistoryActionListener() {
            @Override
            public void onDelete(int position) {
                if (position < 0 || position >= historyList.size()) return;
                historyList.remove(position);
                saveHistoryList();
                adapter.notifyItemRemoved(position);
                adapter.notifyItemRangeChanged(position, historyList.size());
            }

            @Override
            public void onItemClick(int position) {
                String entry = historyList.get(position);
                String[] parts = entry.split("\\|", 7);
                if (parts.length >= 7 && !parts[6].isEmpty()) {
                    Intent intent = new Intent(HistoryActivity.this, PlanResultActivity.class);
                    intent.putExtra("plan_json", parts[6]);
                    intent.putExtra("destination", parts[0]);
                    startActivity(intent);
                } else {
                    Toast.makeText(HistoryActivity.this, "该记录无缓存行程，请重新生成", Toast.LENGTH_SHORT).show();
                }
            }
        });
        rvHistory.setAdapter(adapter);

        btnClearAll.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("确认清空")
                    .setMessage("确定清空所有历史记录吗？")
                    .setPositiveButton("确定", (dialog, which) -> {
                        prefs.edit().remove(MainActivity.HISTORY_KEY).apply();
                        historyList.clear();
                        adapter.notifyDataSetChanged();
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });
    }

    private List<String> loadHistory() {
        Set<String> set = prefs.getStringSet(MainActivity.HISTORY_KEY, new LinkedHashSet<>());
        return new ArrayList<>(set);
    }

    private void saveHistoryList() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putStringSet(MainActivity.HISTORY_KEY, new LinkedHashSet<>(historyList));
        editor.apply();
    }
}