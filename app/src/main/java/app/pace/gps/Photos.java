package app.pace.gps;

import android.content.ContentResolver;
import android.graphics.*;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.*;
import android.util.AtomicFile;
import java.io.*;
import java.util.concurrent.*;

final class Photos {
    static final int THEME=6;
    private final Pace app;
    private final AtomicFile disk;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler ui=new Handler(Looper.getMainLooper());
    Bitmap current;
    boolean busy;
    Photos(Pace app) {
        this.app=app;
        disk=new AtomicFile(new File(app.getFilesDir(),"bubble.jpg"));
        worker.execute(()->{
            Bitmap image=null;
            try(InputStream input=disk.openRead()) {image=BitmapFactory.decodeStream(input);}
            catch(IOException ignored) {}
            Bitmap loaded=image;
            ui.post(()->{
                current=loaded;
                if (loaded==null && app.theme()==THEME) app.prefs.edit().remove("theme").apply();
                update();
            });
        });
    }
    private void update() {
        if (app.home!=null) app.home.dash.refreshPreview();
        else if (app.service!=null) app.service.sync();
    }
    void choose(Uri uri) {
        if (busy) return;
        busy=true;update();
        worker.execute(()->{
            try {
                if (!ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) throw new IOException();
                Bitmap image=decode(uri);
                FileOutputStream output=disk.startWrite();
                try {
                    if (!image.compress(Bitmap.CompressFormat.JPEG,94,output)) throw new IOException();
                    disk.finishWrite(output);
                } catch(IOException | RuntimeException error) {disk.failWrite(output);throw error;}
                ui.post(()->{
                    current=image;busy=false;
                    app.prefs.edit().putInt("theme",THEME).apply();update();
                });
            } catch(IOException | RuntimeException | OutOfMemoryError ex) {
                ui.post(()->{
                    busy=false;update();
                    app.toast("这张图片无法读取，请换一张。","Could not load this image. Try another one.");
                });
            }
        });
    }
    private Bitmap decode(Uri uri) throws IOException {
        ContentResolver cr=app.getContentResolver();
        Bitmap src;
        if (Build.VERSION.SDK_INT>=28) {
            src=ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr,uri),(decoder,info,source)->{
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                decoder.setTargetSampleSize(Crop.sample(info.getSize().getWidth(),info.getSize().getHeight()));
            });
        } else src=legacy(cr,uri);
        if (src==null) throw new IOException();
        Crop crop=new Crop(src.getWidth(),src.getHeight());
        int side=Math.min(Crop.EDGE,crop.side);
        Bitmap result=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(result);
        canvas.drawColor(0xff102629);
        Rect area=new Rect(crop.left,crop.top,crop.left+crop.side,crop.top+crop.side);
        canvas.drawBitmap(src,area,new Rect(0,0,side,side),new Paint(Paint.FILTER_BITMAP_FLAG));
        return result;
    }
    private static Bitmap legacy(ContentResolver cr,Uri uri) throws IOException {
        BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
        try(InputStream in=cr.openInputStream(uri)) {BitmapFactory.decodeStream(in,null,opt);}
        if (opt.outWidth<=0 || opt.outHeight<=0) throw new IOException();
        opt.inSampleSize=Crop.sample(opt.outWidth,opt.outHeight);opt.inJustDecodeBounds=false;
        int orientation=1;
        try(InputStream in=cr.openInputStream(uri)) {
            orientation=new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);
        } catch (IOException ignored) {}
        Bitmap bitmap;
        try(InputStream in=cr.openInputStream(uri)) {bitmap=BitmapFactory.decodeStream(in,null,opt);}
        if (bitmap==null) throw new IOException();
        Matrix m=new Matrix();
        switch (orientation) {
            case 2: m.setScale(-1,1);break;
            case 3: m.setRotate(180);break;
            case 4: m.setScale(1,-1);break;
            case 5: m.setRotate(90);m.postScale(-1,1);break;
            case 6: m.setRotate(90);break;
            case 7: m.setRotate(-90);m.postScale(-1,1);break;
            case 8: m.setRotate(-90);break;
            default:return bitmap;
        }
        return Bitmap.createBitmap(bitmap,0,0,bitmap.getWidth(),bitmap.getHeight(),m,true);
    }
}
