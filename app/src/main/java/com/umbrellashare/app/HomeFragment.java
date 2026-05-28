package com.umbrellashare.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class HomeFragment extends Fragment implements StationAdapter.OnBorrowClickListener {

    private RecyclerView rvStations;
    private StationAdapter adapter;
    private List<Station> stationList = new ArrayList<>();
    
    private TextView tvStatus, tvWelcomeUser, tvWeatherRecommendation;
    private CardView cardActiveRental, cardRateInfo, cardWeatherAlert;
    private String recommendedUmbrellaType = "";
    private final OkHttpClient client = new OkHttpClient();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        rvStations = view.findViewById(R.id.rvStations);
        tvStatus = view.findViewById(R.id.tvStatus);
        tvWelcomeUser = view.findViewById(R.id.tvWelcomeUser);
        cardActiveRental = view.findViewById(R.id.cardActiveRental);
        cardRateInfo = view.findViewById(R.id.cardRateInfo);
        cardWeatherAlert = view.findViewById(R.id.cardWeatherAlert);
        tvWeatherRecommendation = view.findViewById(R.id.tvWeatherRecommendation);
        Button btnScan = view.findViewById(R.id.btnScan);
        Button btnReturn = view.findViewById(R.id.btnReturn);

        // Setup RecyclerView
        rvStations.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new StationAdapter(stationList, this);
        rvStations.setAdapter(adapter);

        SharedPreferences prefs = requireContext().getSharedPreferences("UmbrellaPrefs", Context.MODE_PRIVATE);
        String displayName = prefs.getString("fullName", prefs.getString("username", "User"));
        tvWelcomeUser.setText("Welcome, " + displayName + "!");

        updateRentalUI();
        fetchUserProfile();
        fetchStations();
        fetchWeatherRecommendation();

        btnScan.setOnClickListener(v -> Toast.makeText(getContext(), "Opening QR Scanner...", Toast.LENGTH_SHORT).show());
        btnReturn.setOnClickListener(v -> processReturn());

        return view;
    }

    private void updateRentalUI() {
        if (!isAdded()) return;
        SharedPreferences prefs = requireContext().getSharedPreferences("UmbrellaPrefs", Context.MODE_PRIVATE);
        boolean isRenting = prefs.getBoolean("isRenting", false);
        if (isRenting) {
            cardActiveRental.setVisibility(View.VISIBLE);
            cardRateInfo.setVisibility(View.GONE);
        } else {
            cardActiveRental.setVisibility(View.GONE);
            cardRateInfo.setVisibility(View.VISIBLE);
        }
    }

    private void processReturn() {
        Toast.makeText(getContext(), "Contacting Server for Return...", Toast.LENGTH_SHORT).show();

        SharedPreferences prefs = requireContext().getSharedPreferences("UmbrellaPrefs", Context.MODE_PRIVATE);
        String username = prefs.getString("username", "");

        okhttp3.RequestBody formBody = new okhttp3.FormBody.Builder()
                .add("username", username)
                .build();

        Request request = new Request.Builder()
                .url(NetworkConfig.RETURN_URL)
                .post(formBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Return Connection Failed: Backend Offline", Toast.LENGTH_LONG).show();
                    });
                }
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    final String responseBody = response.body() != null ? response.body().string() : "No message from server";
                    if (response.isSuccessful()) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                Toast.makeText(getContext(), responseBody, Toast.LENGTH_LONG).show();
                                SharedPreferences prefsRental = requireContext().getSharedPreferences("UmbrellaPrefs", Context.MODE_PRIVATE);
                                prefsRental.edit().putBoolean("isRenting", false).apply();
                                updateRentalUI();
                                fetchStations();
                                fetchUserProfile(); 
                            });
                        }
                    } else {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                // Show exact error from your RentalController
                                Toast.makeText(getContext(), responseBody, Toast.LENGTH_LONG).show();
                            });
                        }
                    }
                }
            }
        });
    }

    private void fetchStations() {
        Request request = new Request.Builder()
                .url(NetworkConfig.DB_CHECK_URL)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        tvStatus.setText("Offline. Using Mock Data.");
                        addMockStations();
                    });
                }
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    if (response.isSuccessful() && response.body() != null) {
                        final String rawJson = response.body().string();
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> parseAndDisplayStations(rawJson));
                        }
                    } else if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            tvStatus.setText("Server Error. Using Mock Data.");
                            addMockStations();
                        });
                    }
                }
            }
        });
    }

    private void parseAndDisplayStations(String json) {
        try {
            JSONArray array = new JSONArray(json);
            stationList.clear();
            if (array.length() == 0) {
                tvStatus.setText("No stations nearby.");
                adapter.notifyDataSetChanged();
                return;
            }
            tvStatus.setVisibility(View.GONE);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                
                // FIX: Check multiple possible JSON keys to avoid "Unknown Station"
                String name = obj.optString("NAME", obj.optString("name", "Unknown Station"));
                String address = obj.optString("ADDRESS", obj.optString("address", "Unknown Address"));
                int available = obj.optInt("AVAILABLE_QUANTITY", obj.optInt("available_quantity", 0));
                int capacity = obj.optInt("CAPACITY", obj.optInt("capacity", 10));

                stationList.add(new Station(name, address, available, capacity));
            }
            adapter.notifyDataSetChanged();
        } catch (Exception e) {
            addMockStations();
        }
    }

    private void addMockStations() {
        stationList.clear();
        tvStatus.setVisibility(View.GONE);
        stationList.add(new Station("Library Station", "Building A, Campus North", 10, 20));
        stationList.add(new Station("Tianhe Station", "No. 30 Beijing Road", 5, 15));
        adapter.notifyDataSetChanged();
    }

    @Override
    public void onBorrowClick(Station station) {
        fetchAvailableTypes(station);
    }

    private void fetchAvailableTypes(Station station) {
        Toast.makeText(getContext(), "Checking stock...", Toast.LENGTH_SHORT).show();
        
        Request request = new Request.Builder()
                .url(NetworkConfig.TYPES_URL + "?stationName=" + station.getName())
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Error checking stock. Using default.", Toast.LENGTH_SHORT).show();
                        showBorrowDialog(station, new ArrayList<String>() {{ add("Folding"); }});
                    });
                }
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    if (response.isSuccessful() && response.body() != null) {
                        final String rawJson = response.body().string();
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                try {
                                    JSONArray array = new JSONArray(rawJson);
                                    List<String> types = new ArrayList<>();
                                    for (int i = 0; i < array.length(); i++) {
                                        types.add(array.getString(i));
                                    }
                                    if (types.isEmpty()) {
                                        Toast.makeText(getContext(), "No umbrellas available at this station.", Toast.LENGTH_LONG).show();
                                    } else {
                                        showBorrowDialog(station, types);
                                    }
                                } catch (Exception e) {
                                    showBorrowDialog(station, new ArrayList<String>() {{ add("Folding"); }});
                                }
                            });
                        }
                    }
                }
            }
        });
    }

    private void showBorrowDialog(Station station, List<String> availableTypes) {
        if (getContext() == null) return;

        String[] typesArray = availableTypes.toArray(new String[0]);
        final String[] selectedType = {typesArray[0]};
        int defaultSelection = 0;

        // Smart Logic: Check if recommended type is available
        for (int i = 0; i < typesArray.length; i++) {
            if (typesArray[i].equalsIgnoreCase(recommendedUmbrellaType)) {
                defaultSelection = i;
                selectedType[0] = typesArray[i];
                break;
            }
        }

        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(getContext());
        
        // Use Title for the main information
        String title = "Borrow from " + station.getName();
        if (!recommendedUmbrellaType.isEmpty()) {
            title += "\n(Tip: " + recommendedUmbrellaType + " recommended)";
        }
        builder.setTitle(title);
        
        // DO NOT use setMessage() if you want the single choice items to show correctly in some themes
        // Or at least keep it very short.

        builder.setSingleChoiceItems(typesArray, defaultSelection, (dialog, which) -> {
            selectedType[0] = typesArray[which];
        });
        
        builder.setPositiveButton("PAY & BORROW", (dialog, which) -> {
            processPayment(station, selectedType[0]);
        });
        
        builder.setNegativeButton("CANCEL", null);
        builder.show();
    }

    private void processPayment(Station station, String type) {
        Toast.makeText(getContext(), "Processing Payment for " + type + "...", Toast.LENGTH_SHORT).show();

        SharedPreferences prefs = requireContext().getSharedPreferences("UmbrellaPrefs", Context.MODE_PRIVATE);
        String username = prefs.getString("username", "");

        okhttp3.RequestBody formBody = new okhttp3.FormBody.Builder()
                .add("username", username)
                .add("amount", "3.5")
                .build();

        Request request = new Request.Builder()
                .url(NetworkConfig.DEDUCT_BALANCE_URL)
                .post(formBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Payment Connection Failed", Toast.LENGTH_LONG).show();
                    });
                }
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    if (response.isSuccessful()) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                Toast.makeText(getContext(), "Payment Successful! Requesting " + type + "...", Toast.LENGTH_SHORT).show();
                                startRentalRecord(username, station, type);
                            });
                        }
                    } else {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                Toast.makeText(getContext(), "Payment Failed: Insufficient Balance", Toast.LENGTH_LONG).show();
                            });
                        }
                    }
                }
            }
        });
    }

    private void startRentalRecord(String username, Station station, String type) {
        okhttp3.RequestBody formBody = new okhttp3.FormBody.Builder()
                .add("username", username)
                .add("stationName", station.getName())
                .add("type", type)
                .build();

        Request request = new Request.Builder()
                .url(NetworkConfig.BASE_URL + "/api/rental/borrow")
                .post(formBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Rental Failed: Station Offline", Toast.LENGTH_LONG).show();
                    });
                }
            }
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    final String responseBody = response.body() != null ? response.body().string() : "Unknown Error";
                    if (response.isSuccessful()) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                Toast.makeText(getContext(), "Enjoy your " + type + " umbrella! ☂️", Toast.LENGTH_LONG).show();
                                
                                station.setAvailable(station.getAvailable() - 1);
                                adapter.notifyDataSetChanged();
                                
                                SharedPreferences prefsRental = requireContext().getSharedPreferences("UmbrellaPrefs", Context.MODE_PRIVATE);
                                prefsRental.edit().putBoolean("isRenting", true).apply();
                                updateRentalUI();
                                fetchUserProfile();
                            });
                        }
                    } else {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                Toast.makeText(getContext(), responseBody, Toast.LENGTH_LONG).show();
                            });
                        }
                    }
                }
            }
        });
    }

    private void fetchUserProfile() {
        SharedPreferences prefs = requireContext().getSharedPreferences("UmbrellaPrefs", Context.MODE_PRIVATE);
        String username = prefs.getString("username", "");

        if (username.isEmpty()) return;

        Request request = new Request.Builder()
                .url(NetworkConfig.PROFILE_URL + "?username=" + username)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    if (response.isSuccessful() && response.body() != null) {
                        final String rawJson = response.body().string();
                        try {
                            JSONObject obj = new JSONObject(rawJson);
                            String fullName = obj.optString("name", obj.optString("fullName", ""));
                            String balance = obj.optString("balance", "0.00");
                            int creditScore = obj.optInt("credit_score", 100);

                            if (getActivity() != null) {
                                SharedPreferences.Editor editor = getActivity().getSharedPreferences("UmbrellaPrefs", Context.MODE_PRIVATE).edit();
                                if (!fullName.isEmpty()) {
                                    editor.putString("fullName", fullName);
                                    getActivity().runOnUiThread(() -> tvWelcomeUser.setText("Welcome, " + fullName + "!"));
                                }
                                editor.putString("balance", balance);
                                editor.putInt("creditScore", creditScore);
                                editor.apply();
                            }
                        } catch (Exception ignored) {}
                    }
                }
            }
        });
    }

    private void fetchWeatherRecommendation() {
        Request request = new Request.Builder()
                .url(NetworkConfig.WEATHER_RECOMMEND_URL)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        cardWeatherAlert.setVisibility(View.GONE);
                    });
                }
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    if (response.isSuccessful() && response.body() != null) {
                        final String rawJson = response.body().string();
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                try {
                                    JSONObject obj = new JSONObject(rawJson);
                                    String recommendation = obj.optString("recommendation");
                                    String alertMessage = obj.optString("alertMessage");
                                    String condition = obj.optString("condition");
                                    recommendedUmbrellaType = obj.optString("recommendedType", "");

                                    tvWeatherRecommendation.setText(recommendation);
                                    cardWeatherAlert.setVisibility(View.VISIBLE);

                                    // Simulate "Notification" for Rainy/Stormy weather
                                    if (condition.equalsIgnoreCase("Rainy") || condition.equalsIgnoreCase("Stormy")) {
                                        showWeatherNotification(alertMessage);
                                    }
                                } catch (Exception e) {
                                    cardWeatherAlert.setVisibility(View.GONE);
                                }
                            });
                        }
                    }
                }
            }
        });
    }

    private void showWeatherNotification(String message) {
        if (getContext() == null) return;
        new androidx.appcompat.app.AlertDialog.Builder(getContext())
                .setTitle("Weather Reminder ☂️")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }
}