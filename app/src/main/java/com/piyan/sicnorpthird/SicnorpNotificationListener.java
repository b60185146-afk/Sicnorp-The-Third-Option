<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/call_bg">

    <View
        android:id="@id/glowRed"
        android:layout_width="200dp"
        android:layout_height="200dp"
        android:layout_gravity="center_horizontal|bottom"
        android:layout_marginBottom="40dp" />

    <View
        android:id="@id/glowGreen"
        android:layout_width="200dp"
        android:layout_height="200dp"
        android:layout_gravity="bottom|start"
        android:layout_marginStart="20dp"
        android:layout_marginBottom="20dp" />

    <View
        android:id="@id/glowPurple"
        android:layout_width="200dp"
        android:layout_height="200dp"
        android:layout_gravity="bottom|end"
        android:layout_marginEnd="20dp"
        android:layout_marginBottom="20dp" />

    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:fillViewport="true">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical"
            android:gravity="center_horizontal"
            android:paddingTop="28dp"
            android:paddingBottom="24dp"
            android:paddingStart="20dp"
            android:paddingEnd="20dp">

            <ImageView
                android:id="@id/ivPhoto"
                android:layout_width="126dp"
                android:layout_height="126dp"
                android:src="@drawable/ic_avatar_line" />

            <TextView
                android:id="@id/tvNumber"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="14dp"
                android:textSize="17sp"
                android:textColor="@color/incall_info"
                android:fontFamily="serif"
                android:gravity="center" />

            <TextView
                android:id="@id/tvCaller"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:textSize="36sp"
                android:textColor="@color/incall_number"
                android:fontFamily="serif"
                android:gravity="center" />

            <TextView
                android:id="@id/tvApp"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="6dp"
                android:textSize="18sp"
                android:textColor="@color/incall_app"
                android:fontFamily="serif"
                android:gravity="center" />

            <Space
                android:layout_width="match_parent"
                android:layout_height="0dp"
                android:layout_weight="3" />

            <ImageButton
                android:id="@id/btnReddet"
                android:layout_width="128dp"
                android:layout_height="128dp"
                android:padding="34dp"
                android:background="@drawable/circle_red"
                android:src="@drawable/ic_phone_down"
                android:scaleType="fitCenter"
                android:tint="@color/incall_icon_tint" />

            <LinearLayout
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="20dp"
                android:orientation="horizontal"
                android:gravity="center_horizontal">

                <ImageButton
                    android:id="@id/btnKabul"
                    android:layout_width="128dp"
                    android:layout_height="128dp"
                    android:padding="34dp"
                    android:background="@drawable/circle_green"
                    android:src="@drawable/ic_phone_up"
                    android:scaleType="fitCenter"
                    android:tint="@color/incall_icon_tint" />

                <Space
                    android:layout_width="24dp"
                    android:layout_height="1dp" />

                <ImageButton
                    android:id="@id/btnSicnorp"
                    android:layout_width="128dp"
                    android:layout_height="128dp"
                    android:padding="34dp"
                    android:background="@drawable/circle_purple"
                    android:src="@drawable/ic_phone_up"
                    android:scaleType="fitCenter"
                    android:tint="@color/incall_icon_tint"
                    android:scaleX="-1" />
            </LinearLayout>

            <Space
                android:layout_width="match_parent"
                android:layout_height="0dp"
                android:layout_weight="2" />
        </LinearLayout>
    </ScrollView>
</FrameLayout>