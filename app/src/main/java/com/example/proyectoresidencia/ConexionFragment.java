package com.example.proyectoresidencia;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;

public class ConexionFragment extends Fragment {

    private TabLayout tabLayout;
    private ViewPager2 viewPager2;
    private ViewPagerAdapter2 adapter;

    public ConexionFragment() {
        // Constructor vacío obligatorio
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_conexion, container, false);

        tabLayout = view.findViewById(R.id.tab_layout);
        viewPager2 = view.findViewById(R.id.view_pager);
        tabLayout.setBackgroundColor(getResources().getColor(R.color.white));
        tabLayout.setSelectedTabIndicatorColor(getResources().getColor(R.color.black));


        tabLayout.addTab(crearTabPersonalizado("Documentos"));

        adapter = new ViewPagerAdapter2(getChildFragmentManager(), getLifecycle());
        viewPager2.setAdapter(adapter);

        //Seleccionar pestaña si se pasa el argumento
        Bundle args = getArguments();
        if (args != null && "documentos".equals(args.getString("mostrar"))) {
            viewPager2.post(() -> {
                viewPager2.setCurrentItem(0);
                tabLayout.selectTab(tabLayout.getTabAt(0));
            });
        }

        // Sincronización entre TabLayout y ViewPager2
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                viewPager2.setCurrentItem(tab.getPosition());
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        viewPager2.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                @Override public void onPageSelected(int position) {
                    tabLayout.selectTab(tabLayout.getTabAt(position));
                }
        });
        return view;
    }
    private TabLayout.Tab crearTabPersonalizado(String texto) {
        TabLayout.Tab tab = tabLayout.newTab();
        TextView textView = new TextView(getContext());
        textView.setText(texto);
        textView.setTextSize(16);
        textView.setTextColor(getResources().getColor(R.color.black));
        textView.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.ptsansbold));
        textView.setGravity(Gravity.CENTER);
        tab.setCustomView(textView);
        return tab;
    }

}
