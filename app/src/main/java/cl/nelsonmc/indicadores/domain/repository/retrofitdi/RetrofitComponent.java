package cl.nelsonmc.indicadores.domain.repository.retrofitdi;

import javax.inject.Singleton;
import cl.nelsonmc.indicadores.presentation.indicadores.IndicadorActivity;
import cl.nelsonmc.indicadores.presentation.MainActivityModelView;
import dagger.Component;

//puente entre los modulos y el codigo que solicita la inyeccion
@Singleton
@Component(modules = RetrofitModule.class)
public interface RetrofitComponent {
    void inject(MainActivityModelView mainActivityModelView);
    void inject(IndicadorActivity indicadorActivity);
}
