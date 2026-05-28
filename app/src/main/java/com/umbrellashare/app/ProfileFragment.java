package com.umbrellashare.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class ProfileFragment extends Fragment {

    private TextView tvProfileName, tvProfilePhone, tvProfileBalance, tvCreditScore, tvEmptyHistory;
    private LinearLayout historyContainer, layoutHistorySection;
    private final OkHttpClient client = new OkHttpClient();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        tvProfileName = view.findViewById(R.id.tvProfileName);
        tvProfilePhone = view.findViewById(R.id.tvProfilePhone);
        tvProfileBalance = view.findViewById(R.id.tvProfileBalance);
        tvCreditScore = view.findViewById(R.id.tvCreditScore);
        historyContainer = view.findViewById(R.id.historyContainer);
        layoutHistorySection = view.findViewById(R.id.layoutHistorySection);
        tvEmptyHistory = view.findViewById(R.id.tvEmptyHistory);
        Button btnLogout = view.findViewById(R.id.btnLogout);

        SharedPreferences prefs = requireContext().getSharedPreferences("UmbrellaPrefs", Context.MODE_PRIVATE);
        String fullName = prefs.getString("fullName", prefs.getString("username", "User"));
        String phone = prefs.getString("phone", "No Phone");
        String balance = prefs.getString("balance", "0.00");
        int creditScore = prefs.getInt("creditScore", 100);

        tvProfileName.setText(fullName);
        tvProfilePhone.setText(phone);
        tvProfileBalance.setText("¥ " + balance);
        tvCreditScore.setText("Credit Score: " + creditScore);

        fetchProfileData();
        fetchRentalHistory();

        btnLogout.setOnClickListener(v -> {
            SharedPreferences.Editor editor = prefs.edit();
            editor.clear();
            editor.apply();
            
            Toast.makeText(getContext(), "Logged out", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(getActivity(), LoginActivity.class));
            if (getActivity() != null) getActivity().finish();
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh profile data every time the user looks at this fragment
        fetchProfileData();
        fetchRentalHistory();
    }

    private void fetchRentalHistory() {
        SharedPreferences prefs = requireContext().getSharedPreferences("UmbrellaPrefs", Context.MODE_PRIVATE);
        String username = prefs.getString("username", "");

        if (username.isEmpty()) return;

        Request request = new Request.Builder()
                .url(NetworkConfig.HISTORY_URL + "?username=" + username)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        updateHistoryVisibility();
                    });
                }
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    if (response.isSuccessful() && response.body() != null) {
                        final String rawJson = response.body().string();
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> parseAndDisplayHistory(rawJson));
                        }
                    } else if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            updateHistoryVisibility();
                        });
                    }
                }
            }
        });
    }

    private void parseAndDisplayHistory(String json) {
        try {
            JSONArray array = new JSONArray(json);
            historyContainer.removeAllViews();
            
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                
                // FIX: Check multiple possible keys for the station name (matching backend aliases)
                String station = obj.optString("start_station", obj.optString("START_STATION", ""));
                if (station.isEmpty()) station = obj.optString("station_name", obj.optString("STATION_NAME", ""));
                if (station.isEmpty()) station = obj.optString("name", obj.optString("NAME", "Unknown Station"));
                
                String time = obj.optString("start_time", obj.optString("START_TIME", "Unknown Time"));
                String fee = "¥ " + obj.optString("fee", obj.optString("FEE", "0.00"));
                
                addHistoryItem(station, time, fee);
            }
            updateHistoryVisibility();
        } catch (Exception e) {
            updateHistoryVisibility();
        }
    }

    private void updateHistoryVisibility() {
        if (historyContainer.getChildCount() > 0) {
            layoutHistorySection.setVisibility(View.VISIBLE);
            tvEmptyHistory.setVisibility(View.GONE);
        } else {
            layoutHistorySection.setVisibility(View.GONE);
            tvEmptyHistory.setVisibility(View.VISIBLE);
        }
    }

    private void addHistoryItem(String station, String time, String fee) {
        if (getContext() == null) return;
        
        androidx.cardview.widget.CardView card = new androidx.cardview.widget.CardView(getContext());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 16);
        card.setLayoutParams(params);
        card.setRadius(12f);
        card.setCardElevation(2f);

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 32, 32, 32);

        TextView tvStation = new TextView(getContext());
        tvStation.setText(station);
        tvStation.setTextSize(16);
        tvStation.setTextColor(getResources().getColor(R.color.text_main, getContext().getTheme()));
        tvStation.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView tvTime = new TextView(getContext());
        tvTime.setText(time);
        tvTime.setTextSize(12);
        tvTime.setTextColor(getResources().getColor(R.color.text_secondary, getContext().getTheme()));

        TextView tvFee = new TextView(getContext());
        tvFee.setText(fee);
        tvFee.setTextSize(14);
        tvFee.setTextColor(getResources().getColor(R.color.primary, getContext().getTheme()));
        tvFee.setGravity(android.view.Gravity.END);

        layout.addView(tvStation);
        layout.addView(tvTime);
        layout.addView(tvFee);
        card.addView(layout);
        historyContainer.addView(card);
    }

    private void fetchProfileData() {
        SharedPreferences prefs = requireContext().getSharedPreferences("UmbrellaPrefs", Context.MODE_PRIVATE);
        String username = prefs.getString("username", "");

        if (username.isEmpty()) return;

        Request request = new Request.Builder()
                .url(NetworkConfig.BASE_URL + "/api/users/profile?username=" + username)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                // Ignore for now, stay on defaults
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    if (response.isSuccessful() && response.body() != null) {
                        final String rawJson = response.body().string();
                        // LOGGING FOR DEBUGGING
                        android.util.Log.d("PROFILE_DEBUG", "Raw JSON: " + rawJson);
                        
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                try {
                                    JSONObject obj = new JSONObject(rawJson);
                                    
                                    // Try common phone keys if "phone" is missing
                                    String phone = obj.optString("phone", "");
                                    if (phone.isEmpty()) phone = obj.optString("phoneNumber", "");
                                    if (phone.isEmpty()) phone = obj.optString("mobile", "");
                                    if (phone.isEmpty()) phone = obj.optString("userPhone", "");
                                    
                                    if (phone.isEmpty()) {
                                        phone = "Not Found in JSON";
                                    }

                                    String fullName = obj.optString("name", "User");
                                    if (fullName.equals("User")) fullName = obj.optString("fullName", "User");

                                    String balance = obj.optString("balance", "0.00");
                                    int creditScore = obj.optInt("credit_score", 100);

                                    tvProfileName.setText(fullName);
                                    tvProfilePhone.setText(phone);
                                    tvProfileBalance.setText("¥ " + balance);
                                    tvCreditScore.setText("Credit Score: " + creditScore);

                                    // Save latest data to SharedPreferences
                                    SharedPreferences.Editor editor = requireContext().getSharedPreferences("UmbrellaPrefs", Context.MODE_PRIVATE).edit();
                                    editor.putString("fullName", fullName);
                                    editor.putString("phone", phone);
                                    editor.putString("balance", balance);
                                    editor.putInt("creditScore", creditScore);
                                    editor.apply();
                                } catch (Exception e) {
                                    // Default
                                }
                            });
                        }
                    }
                }
            }
        });
    }
}