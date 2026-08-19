package com.example.proyectoresidencia;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;

public class TramitesFormatosFragment extends Fragment {

    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private TramitesPagerAdapter adapter;

    public TramitesFormatosFragment() {
        // constructor vacío
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_tramites_formatos, container, false);

        tabLayout = view.findViewById(R.id.tabTramites);
        viewPager = view.findViewById(R.id.viewPagerTramites);

        // Colores similares a Proyecto/Empresa
        tabLayout.setSelectedTabIndicatorColor(getResources().getColor(R.color.black));

        // 🔹 Creamos las 3 pestañas con el mismo estilo que Proyecto/Empresa
        tabLayout.addTab(crearTabPersonalizado("Previo"));
        tabLayout.addTab(crearTabPersonalizado("Durante"));
        tabLayout.addTab(crearTabPersonalizado("Final"));

        // Adapter del ViewPager (3 fragments)
        adapter = new TramitesPagerAdapter(getChildFragmentManager(), getLifecycle());
        viewPager.setAdapter(adapter);

        // Sincronizar TabLayout -> ViewPager2
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                viewPager.setCurrentItem(tab.getPosition());
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });

        // Sincronizar ViewPager2 -> TabLayout
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override public void onPageSelected(int position) {
                tabLayout.selectTab(tabLayout.getTabAt(position));
            }
        });

        // Botón X para cerrar
        ImageButton btnCerrar = view.findViewById(R.id.btnCerrarTramites);
        btnCerrar.setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        return view;
    }

    private TabLayout.Tab crearTabPersonalizado(String texto) {
        TabLayout.Tab tab = tabLayout.newTab();
        TextView textView = new TextView(getContext());
        textView.setText(texto);
        textView.setTextSize(14);
        textView.setTextColor(getResources().getColor(R.color.black));
        textView.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.ptsansbold));
        textView.setGravity(Gravity.CENTER);
        tab.setCustomView(textView);
        return tab;
    }
}
