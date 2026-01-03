package com.example.myapplication;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class CardAdapter extends RecyclerView.Adapter<CardAdapter.CardViewHolder> {

    private Context context;
    private List<com.example.myapplication.CardItem> cardItems;

    public CardAdapter(Context context, List<com.example.myapplication.CardItem> cardItems) {
        this.context = context;
        this.cardItems = cardItems;
    }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_card, parent, false);
        return new CardViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        com.example.myapplication.CardItem item = cardItems.get(position);

        holder.cardTitle.setText(item.getTitle());
        holder.cardContent.setText(item.getContent());
        holder.likeCount.setText(String.valueOf(item.getLikeCount()));
        holder.commentCount.setText(String.valueOf(item.getCommentCount()));
        holder.publishTime.setText(item.getPublishTime());

        // 使用资源ID加载图片
        holder.cardImage.setImageResource(item.getImageResId());

        // 设置点击事件
        holder.itemView.setOnClickListener(v -> {
            String url = item.getTargetUrl();
            try {
                Uri webpage = Uri.parse(url);
                Intent intent = new Intent(Intent.ACTION_VIEW, webpage);
                context.startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(context, "无法打开链接", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return cardItems.size();
    }

    public static class CardViewHolder extends RecyclerView.ViewHolder {
        ImageView cardImage;
        TextView cardTitle;
        TextView cardContent;
        TextView likeCount;
        TextView commentCount;
        TextView publishTime;

        public CardViewHolder(@NonNull View itemView) {
            super(itemView);
            //cardImage = itemView.findViewById(R.id.cardImage);
            cardTitle = itemView.findViewById(R.id.cardTitle);
            cardContent = itemView.findViewById(R.id.cardContent);
            //likeCount = itemView.findViewById(R.id.likeCount);
            //commentCount = itemView.findViewById(R.id.commentCount);
            //publishTime = itemView.findViewById(R.id.publishTime);
        }
    }
}
