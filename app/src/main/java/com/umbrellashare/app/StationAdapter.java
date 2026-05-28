package com.umbrellashare.app;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class StationAdapter extends RecyclerView.Adapter<StationAdapter.StationViewHolder> {

    private List<Station> stations;
    private OnBorrowClickListener listener;

    public interface OnBorrowClickListener {
        void onBorrowClick(Station station);
    }

    public StationAdapter(List<Station> stations, OnBorrowClickListener listener) {
        this.stations = stations;
        this.listener = listener;
    }

    @NonNull
    @Override
    public StationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_station, parent, false);
        return new StationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StationViewHolder holder, int position) {
        Station station = stations.get(position);
        holder.tvName.setText(station.getName());
        holder.tvAddress.setText("📍 " + station.getAddress());
        holder.tvQty.setText("Qty: " + station.getAvailable() + "/" + station.getCapacity());
        
        if (station.getAvailable() > 0) {
            holder.tvStatus.setText("● AVAILABLE");
            holder.tvStatus.setTextColor(Color.parseColor("#27AE60"));
            holder.btnBorrow.setVisibility(View.VISIBLE);
        } else {
            holder.tvStatus.setText("● BORROWED");
            holder.tvStatus.setTextColor(Color.RED);
            holder.btnBorrow.setVisibility(View.GONE);
        }

        holder.btnBorrow.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBorrowClick(station);
            }
        });
    }

    @Override
    public int getItemCount() {
        return stations.size();
    }

    public void updateData(List<Station> newStations) {
        this.stations = newStations;
        notifyDataSetChanged();
    }

    static class StationViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvAddress, tvQty, tvStatus;
        Button btnBorrow;

        public StationViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvStationName);
            tvAddress = itemView.findViewById(R.id.tvStationAddress);
            tvQty = itemView.findViewById(R.id.tvStationQty);
            tvStatus = itemView.findViewById(R.id.tvStationStatus);
            btnBorrow = itemView.findViewById(R.id.btnBorrow);
        }
    }
}