package com.example.myapplication;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

public class ImageSliceAdapter extends RecyclerView.Adapter<ImageSliceAdapter.ImageSliceViewHolder> {
    private List<String> sliceImages = new ArrayList<>();

    public void setSliceImages(List<String> images) {
        this.sliceImages = images;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ImageSliceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_image_slice, parent, false);
        return new ImageSliceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageSliceViewHolder holder, int position) {
        String base64Image = sliceImages.get(position);
        if (base64Image != null && !base64Image.isEmpty()) {
            try {
                byte[] decodedString = Base64.decode(base64Image, Base64.DEFAULT);
                ByteArrayInputStream inputStream = new ByteArrayInputStream(decodedString);
                Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                holder.imageView.setImageBitmap(bitmap);
                inputStream.close();
                
                // 设置点击事件，打开图片查看器
                final Context context = holder.itemView.getContext();
                holder.itemView.setOnClickListener(v -> {
                    Intent intent = new Intent(context, ImageViewerActivity.class);
                    intent.putExtra(ImageViewerActivity.EXTRA_IMAGE_BASE64, base64Image);
                    context.startActivity(intent);
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public int getItemCount() {
        return sliceImages.size();
    }

    static class ImageSliceViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;

        ImageSliceViewHolder(View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.imageView);
        }
    }
} 