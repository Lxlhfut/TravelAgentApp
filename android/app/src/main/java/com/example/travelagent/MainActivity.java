package com.example.travelagent;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import okhttp3.*;
import org.json.JSONObject;
import java.io.IOException;
import java.util.*;



public class MainActivity extends AppCompatActivity {

    private AutoCompleteTextView etDays, etBudget, etPeople;
    private EditText etDestination, etDate, etCustomPref;
    private ChipGroup chipGroup;
    private Button btnGenerate, btnHistory, btnFavorites;
    private ProgressBar progressBar;
    private final OkHttpClient client = new OkHttpClient();
    private SharedPreferences prefs;
    private static final String PREFS_NAME = "travel_history";
    static final String HISTORY_KEY = "history_list";

    // 自定义适配器：永远返回全部选项，不做任何过滤
    private static class NoFilterArrayAdapter extends ArrayAdapter<String> {
        private final Filter noFilter = new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                FilterResults results = new FilterResults();
                List<String> list = new ArrayList<>();
                for (int i = 0; i < getCount(); i++) {
                    list.add(getItem(i));
                }
                results.values = list;
                results.count = list.size();
                return results;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                notifyDataSetChanged(); // 刷新下拉列表
            }
        };

        public NoFilterArrayAdapter(Context context, int resource, String[] objects) {
            super(context, resource, objects);
        }

        @Override
        public Filter getFilter() {
            return noFilter;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        etDestination = findViewById(R.id.et_destination);
        etDays = findViewById(R.id.et_days);
        etDate = findViewById(R.id.et_date);
        etBudget = findViewById(R.id.et_budget);
        etPeople = findViewById(R.id.et_people);
        etCustomPref = findViewById(R.id.et_custom_pref);
        chipGroup = findViewById(R.id.chip_group);
        btnGenerate = findViewById(R.id.btn_generate);
        btnHistory = findViewById(R.id.btn_history);
        btnFavorites = findViewById(R.id.btn_favorites);
        progressBar = findViewById(R.id.progress_bar);

        // 使用无过滤适配器，保证每次点击都能看到全部选项
        NoFilterArrayAdapter daysAdapter = new NoFilterArrayAdapter(
                this, android.R.layout.simple_dropdown_item_1line,
                new String[]{"1","2","3","4","5","6","7","8","9","10"});
        etDays.setAdapter(daysAdapter);
        etDays.setThreshold(0);

        NoFilterArrayAdapter peopleAdapter = new NoFilterArrayAdapter(
                this, android.R.layout.simple_dropdown_item_1line,
                new String[]{"1","2","3","4","5","6","7","8","9","10"});
        etPeople.setAdapter(peopleAdapter);
        etPeople.setThreshold(0);

        NoFilterArrayAdapter budgetAdapter = new NoFilterArrayAdapter(
                this, android.R.layout.simple_dropdown_item_1line,
                new String[]{"1000以下","1000-3000元","3000-5000元","5000-8000元","8000-12000元","12000以上"});
        etBudget.setAdapter(budgetAdapter);
        etBudget.setThreshold(1); // 允许输入自定义值，但下拉仍显示全部

        // 点击下拉框时自动全选文字，方便直接修改或重新选择
        etDays.setOnClickListener(v -> {
            etDays.selectAll();
            etDays.showDropDown();
        });
        etPeople.setOnClickListener(v -> {
            etPeople.selectAll();
            etPeople.showDropDown();
        });
        etBudget.setOnClickListener(v -> {
            etBudget.selectAll();
            etBudget.showDropDown();
        });

        // 日期点击弹出日期选择器
        etDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                String dateStr = String.format(Locale.getDefault(), "%d-%02d-%02d", year, month + 1, dayOfMonth);
                etDate.setText(dateStr);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        // 动态添加偏好 Chip
        String[] prefsArray = {"自然风光", "历史文化", "美食", "购物", "休闲度假", "亲子游"};
        for (String p : prefsArray) {
            Chip chip = new Chip(this);
            chip.setText(p);
            chip.setCheckable(true);
            chipGroup.addView(chip);
        }

        btnHistory.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, HistoryActivity.class)));
        btnFavorites.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, FavoritesActivity.class)));

        btnGenerate.setOnClickListener(v -> generatePlan());
    }

    private void generatePlan() {
        String destination = etDestination.getText().toString().trim();
        String daysStr = etDays.getText().toString().trim();
        if (destination.isEmpty() || daysStr.isEmpty()) {
            Toast.makeText(this, "请至少填写目的地和天数", Toast.LENGTH_SHORT).show();
            return;
        }

        int days;
        try {
            days = Integer.parseInt(daysStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "天数格式不正确", Toast.LENGTH_SHORT).show();
            return;
        }

        String date = etDate.getText().toString().trim();
        String budget = etBudget.getText().toString().trim();
        int people;
        try {
            people = Integer.parseInt(etPeople.getText().toString().trim());
        } catch (Exception e) {
            people = 1;
        }
        final int finalPeople = people;

        // 偏好拼接
        StringBuilder prefBuilder = new StringBuilder();
        for (int i = 0; i < chipGroup.getChildCount(); i++) {
            Chip chip = (Chip) chipGroup.getChildAt(i);
            if (chip.isChecked()) {
                if (prefBuilder.length() > 0) prefBuilder.append(",");
                prefBuilder.append(chip.getText());
            }
        }
        String custom = etCustomPref.getText().toString().trim();
        if (!custom.isEmpty()) {
            if (prefBuilder.length() > 0) prefBuilder.append("；");
            prefBuilder.append(custom);
        }
        String preferences = prefBuilder.toString();

        progressBar.setVisibility(View.VISIBLE);
        btnGenerate.setEnabled(false);

        try {
            JSONObject json = new JSONObject();
            json.put("destination", destination);
            json.put("days", days);
            json.put("date", date);
            json.put("preferences", preferences);
            json.put("budget", budget);
            json.put("people", finalPeople);

            RequestBody body = RequestBody.create(
                    json.toString(), MediaType.parse("application/json")
            );
            Request request = new Request.Builder()
                    .url("http://10.38.173.212:8000/plan")
                    .post(body)
                    .build();

            String finalDestination = destination;
            int finalDays = days;
            String finalDate = date;
            String finalPreferences = preferences;
            String finalBudget = budget;

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        btnGenerate.setEnabled(true);
                        Toast.makeText(MainActivity.this, "网络错误: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (!response.isSuccessful()) {
                        runOnUiThread(() -> {
                            progressBar.setVisibility(View.GONE);
                            btnGenerate.setEnabled(true);
                            Toast.makeText(MainActivity.this, "服务器返回错误", Toast.LENGTH_SHORT).show();
                        });
                        return;
                    }
                    String respStr = response.body().string();
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        btnGenerate.setEnabled(true);
                        saveHistory(finalDestination, finalDays, finalDate, finalPreferences, finalBudget, finalPeople, respStr);
                        Intent intent = new Intent(MainActivity.this, PlanResultActivity.class);
                        intent.putExtra("plan_json", respStr);
                        intent.putExtra("destination", finalDestination);
                        startActivity(intent);
                    });
                }
            });
        } catch (Exception e) {
            progressBar.setVisibility(View.GONE);
            btnGenerate.setEnabled(true);
            Toast.makeText(this, "JSON 构建失败", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveHistory(String dest, int days, String date, String pref, String budget, int people, String planJson) {
        Set<String> historySet = prefs.getStringSet(HISTORY_KEY, new LinkedHashSet<>());
        List<String> historyList = new ArrayList<>(historySet);
        String entry = dest + "|" + days + "|" + date + "|" + pref + "|" + budget + "|" + people + "|" + planJson;
        historyList.remove(entry);
        historyList.add(0, entry);
        if (historyList.size() > 10) {
            historyList = historyList.subList(0, 10);
        }
        SharedPreferences.Editor editor = prefs.edit();
        editor.putStringSet(HISTORY_KEY, new LinkedHashSet<>(historyList));
        editor.apply();
    }
}