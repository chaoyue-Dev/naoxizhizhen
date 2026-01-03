package com.example.myapplication;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class NewsAdapter extends RecyclerView.Adapter<NewsAdapter.NewsViewHolder> {
    
    private List<NewsItem> newsList;
    private OnNewsItemClickListener listener;
    
    public interface OnNewsItemClickListener {
        void onNewsItemClick(NewsItem newsItem, int position);
    }
    
    public NewsAdapter(List<NewsItem> newsList) {
        this.newsList = newsList;
    }
    
    public void setOnNewsItemClickListener(OnNewsItemClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public NewsViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_news, parent, false);
        return new NewsViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NewsViewHolder holder, int position) {
        NewsItem newsItem = newsList.get(position);
        
        holder.tvTitle.setText(newsItem.getTitle());
        holder.tvSummary.setText(newsItem.getSummary());
        holder.tvSource.setText(newsItem.getSource());
        holder.tvDate.setText(newsItem.getDate());
        
        // 设置图标颜色
        holder.ivIcon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), newsItem.getIconTint()));
        
        // 设置点击事件
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onNewsItemClick(newsItem, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return newsList.size();
    }
    
    public void updateData(List<NewsItem> newsList) {
        this.newsList = newsList;
        notifyDataSetChanged();
    }
    
    static class NewsViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvTitle, tvSummary, tvSource, tvDate;
        
        public NewsViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.ivNewsIcon);
            tvTitle = itemView.findViewById(R.id.tvNewsTitle);
            tvSummary = itemView.findViewById(R.id.tvNewsSummary);
            tvSource = itemView.findViewById(R.id.tvNewsSource);
            tvDate = itemView.findViewById(R.id.tvNewsDate);
        }
    }
} 