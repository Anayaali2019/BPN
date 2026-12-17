package com.crownprodcutions.bpn.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.Order;
import com.crownprodcutions.bpn.utils.PriceFormatter;
import java.util.List;

public class OrderListAdapter extends RecyclerView.Adapter<OrderListAdapter.OrderViewHolder> {
    public interface OnOrderClickListener {
        void onOrderClick(Order order);
    }

    private final List<Order> orders;
    private final OnOrderClickListener listener;

    public OrderListAdapter(List<Order> orders, OnOrderClickListener listener) {
        this.orders = orders;
        this.listener = listener;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_order, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Order order = orders.get(position);
        holder.textTitle.setText(order.documentName != null ? order.documentName : order.id);
        double amt = order.finalTotal != null ? order.finalTotal : order.estimatedTotal;
        holder.textAmount.setText(PriceFormatter.format(order.currency, amt));
        holder.textMeta.setText(order.service + " · " + order.copies + " copies · " + order.paperSize);
        holder.textStatus.setText(order.status != null ? order.status.replace('_', ' ') : "submitted");
        holder.itemView.setOnClickListener(v -> listener.onOrderClick(order));
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView textTitle;
        TextView textAmount;
        TextView textMeta;
        TextView textStatus;

        OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            textTitle = itemView.findViewById(R.id.textOrderTitle);
            textAmount = itemView.findViewById(R.id.textOrderAmount);
            textMeta = itemView.findViewById(R.id.textOrderMeta);
            textStatus = itemView.findViewById(R.id.textOrderStatus);
        }
    }
}
