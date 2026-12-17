package com.crownprodcutions.bpn.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.Quotation;
import com.crownprodcutions.bpn.utils.PriceFormatter;
import java.util.List;

public class QuotationAdapter extends RecyclerView.Adapter<QuotationAdapter.QuoteViewHolder> {
    public interface OnQuoteClickListener {
        void onQuoteClick(Quotation quotation);
    }

    private final List<Quotation> quotations;
    private final OnQuoteClickListener listener;

    public QuotationAdapter(List<Quotation> quotations, OnQuoteClickListener listener) {
        this.quotations = quotations;
        this.listener = listener;
    }

    @NonNull
    @Override
    public QuoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_quotation, parent, false);
        return new QuoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull QuoteViewHolder holder, int position) {
        Quotation q = quotations.get(position);
        holder.textShop.setText(q.shopName);
        holder.textTotal.setText(PriceFormatter.format("PKR", q.totalAmount));
        holder.textNotes.setText(q.notes != null && !q.notes.isEmpty() ? q.notes : "Standard print quotation");
        holder.textStatus.setText("Status: " + q.status);
        holder.itemView.setOnClickListener(v -> listener.onQuoteClick(q));
    }

    @Override
    public int getItemCount() {
        return quotations.size();
    }

    static class QuoteViewHolder extends RecyclerView.ViewHolder {
        TextView textShop;
        TextView textTotal;
        TextView textNotes;
        TextView textStatus;

        QuoteViewHolder(@NonNull View itemView) {
            super(itemView);
            textShop = itemView.findViewById(R.id.textQuoteShop);
            textTotal = itemView.findViewById(R.id.textQuoteTotal);
            textNotes = itemView.findViewById(R.id.textQuoteNotes);
            textStatus = itemView.findViewById(R.id.textQuoteStatus);
        }
    }
}
