package com.ljx.susheguanli.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.Event;
import com.ljx.susheguanli.data.AppDatabase;
import com.ljx.susheguanli.data.entity.User;

import java.util.List;

/**
 * 账号与权限管理：修改当前账号密码；总管理员可管理所有账号的角色、负责楼栋和启停状态。
 */
public class AccountViewModel extends AndroidViewModel {
    private final AuthRepository authRepository;
    private final AppDatabase db;
    private final SessionManager session;
    private final MutableLiveData<Event<Integer>> message = new MutableLiveData<>();

    public AccountViewModel(@NonNull Application application) {
        super(application);
        db = AppDatabase.get(application);
        authRepository = new AuthRepository(db.userDao());
        session = new SessionManager(application);
    }

    public SessionManager session() {
        return session;
    }

    public LiveData<List<User>> users() {
        return authRepository.observeAllUsers();
    }

    public LiveData<List<String>> buildings() {
        return db.dormDao().observeBuildings();
    }

    public LiveData<Event<Integer>> message() {
        return message;
    }

    public void changePassword(String oldPassword, String newPassword, String confirm) {
        if (oldPassword == null || oldPassword.isEmpty()) {
            message.setValue(new Event<>(R.string.err_old_password_empty));
            return;
        }
        int err = AuthValidator.checkNewPassword(newPassword, confirm);
        if (err != 0) {
            message.setValue(new Event<>(err));
            return;
        }
        long userId = session.userId();
        AppExecutors.io().execute(() -> {
            AuthRepository.PasswordResult r = authRepository.changePassword(userId, oldPassword, newPassword);
            int msg = r == AuthRepository.PasswordResult.OK ? R.string.msg_password_changed
                    : r == AuthRepository.PasswordResult.WRONG_OLD ? R.string.err_old_password_wrong
                    : R.string.err_account_missing;
            message.postValue(new Event<>(msg));
        });
    }

    public void updateAccount(long targetUserId, String role, String managedBuilding, boolean enabled) {
        AppExecutors.io().execute(() -> {
            AuthRepository.AccountUpdateResult r =
                    authRepository.updateAccount(targetUserId, role, managedBuilding, enabled);
            if (r == AuthRepository.AccountUpdateResult.OK) {
                if (targetUserId == session.userId()) {
                    User self = db.userDao().findById(targetUserId);
                    if (self != null) {
                        session.refreshFrom(self);
                    }
                }
                message.postValue(new Event<>(R.string.msg_account_updated));
            } else if (r == AuthRepository.AccountUpdateResult.LAST_ADMIN) {
                message.postValue(new Event<>(R.string.err_last_admin));
            } else {
                message.postValue(new Event<>(R.string.err_account_missing));
            }
        });
    }
}
