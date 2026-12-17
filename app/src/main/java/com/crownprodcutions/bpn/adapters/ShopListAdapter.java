package com.crownprodcutions.bpn.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.Shop;
import java.util.List;

public class ShopListAdapter extends RecyclerView.Adapter<ShopListAdapter.ShopViewHolder> {
    public interface OnShopClickListener {
        void onShopClick(Shop shop);
    }

    private final List<Shop> shops;
    private final OnShopClickListener listener;

    public ShopListAdapter(List<Shop> shops, OnShopClickListener listener) {
        this.shops = shops;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ShopViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_shop, parent, false);
        return new ShopViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ShopViewHolder holder, int position) {
        Shop shop = shops.get(position);
        holder.textName.setText(shop.name);
        holder.textRating.setText(String.format("%.1f (%d)", shop.ratingAverage, shop.reviewCount));
        String distText = shop.distanceKm != null ? String.format(" · %.1f km", shop.distanceKm) : "";
        holder.textMeta.setText(shop.address + distText);
        Double bw = shop.pricing != null ? shop.pricing.get("a4-sgl-blackandwhite") : null;
        holder.textPricing.setText(bw != null ? "From PKR " + bw + "/page · " + (shop.isOpen ? "Open" : "Closed") : shop.workingHours);
        holder.itemView.setOnClickListener(v -> listener.onShopClick(shop));
    }

    @Override
    public int getItemCount() {
        return shops.size();
    }

    static class ShopViewHolder extends RecyclerView.ViewHolder {
        TextView textName;
        TextView textRating;
        TextView textMeta;
        TextView textPricing;

        ShopViewHolder(@NonNull View itemView) {
            super(itemView);
            textName = itemView.findViewById(R.id.textShopName);
            textRating = itemView.findViewById(R.id.textShopRating);
            textMeta = itemView.findViewById(R.id.textShopMeta);
            textPricing = itemView.findViewById(R.id.textShopPricing);
        }
    }
}
