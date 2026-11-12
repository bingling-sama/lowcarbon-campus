package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.dao.impl.CategoryDaoImpl;
import com.campus.lowcarbon.dao.impl.CirculationDaoImpl;
import com.campus.lowcarbon.dao.impl.EvaluationDaoImpl;
import com.campus.lowcarbon.dao.impl.FavoriteDaoImpl;
import com.campus.lowcarbon.dao.impl.ItemDaoImpl;
import com.campus.lowcarbon.dao.impl.UserDaoImpl;

/**
 * DAO 工厂（简单工厂模式）。
 * 统一提供各数据访问对象实例，屏蔽实现细节。
 */
public final class DaoFactory {

    private DaoFactory() {
    }

    public static UserDao getUserDao() {
        return UserDaoImpl.getInstance();
    }

    public static ItemDao getItemDao() {
        return ItemDaoImpl.getInstance();
    }

    public static CirculationDao getCirculationDao() {
        return CirculationDaoImpl.getInstance();
    }

    public static EvaluationDao getEvaluationDao() {
        return EvaluationDaoImpl.getInstance();
    }

    public static FavoriteDao getFavoriteDao() {
        return FavoriteDaoImpl.getInstance();
    }

    public static CategoryDao getCategoryDao() {
        return CategoryDaoImpl.getInstance();
    }
}
