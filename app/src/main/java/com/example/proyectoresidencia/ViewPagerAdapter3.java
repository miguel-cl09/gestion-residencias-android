package com.example.proyectoresidencia;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class ViewPagerAdapter3 extends FragmentStateAdapter {

    public ViewPagerAdapter3(@NonNull FragmentManager fragmentManager, @NonNull Lifecycle lifecycle){
        super(fragmentManager, lifecycle);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        if (position == 1) {
            return new EmpresaFragment(); // Segundo fragmento
        }
        return new ProyectoFragment(); // Primer fragmento
    }

    @Override
    public int getItemCount() {
        return 2;
    }
}
