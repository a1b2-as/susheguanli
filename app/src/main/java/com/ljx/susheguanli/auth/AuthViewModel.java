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

/**
 * 登录页和注册页共用的 ViewModel：做输入校验，在后台线程访问数据库，把结果通过 LiveData 交给页面。
 */
public class AuthViewModel extends AndroidViewModel {

    /** 登录或注册的结果 */
    public static class Result {
        public final boolean success;
        /** 提示文字的字符串资源 id */
        public final int messageRes;
        public final String username;

        Result(boolean success, int messageRes, String username) {
            this.success = success;
            this.messageRes = messageRes;
            this.username = username;
        }
    }

    private final AuthRepository repository;
    private final SessionManager session;
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Event<Result>> result = new MutableLiveData<>();

    public AuthViewModel(@NonNull Application application) {
        super(application);
        repository = new AuthRepository(AppDatabase.get(application).userDao());
        session = new SessionManager(application);
    }

    public LiveData<Boolean> loading() {
        return loading;
    }

    public LiveData<Event<Result>> result() {
        return result;
    }

    public void login(String username, String password, boolean keepLogin) {
        if (username.isEmpty()) {
            fail(R.string.err_username_empty);
            return;
        }
        if (password.isEmpty()) {
            fail(R.string.err_password_empty);
            return;
        }
        loading.setValue(true);
        AppExecutors.io().execute(() -> {
            AuthRepository.LoginResult lr = repository.loginWithStatus(username, password);
            if (lr.status == AuthRepository.LoginStatus.OK) {
                User user = lr.user;
                session.login(user.id, user.username, user.role, user.managedBuilding, keepLogin);
                result.postValue(new Event<>(new Result(true, R.string.msg_login_ok, user.username)));
            } else if (lr.status == AuthRepository.LoginStatus.DISABLED) {
                result.postValue(new Event<>(new Result(false, R.string.err_account_disabled, username)));
            } else {
                result.postValue(new Event<>(new Result(false, R.string.err_login_failed, username)));
            }
            loading.postValue(false);
        });
    }

    public void register(String username, String password, String confirm) {
        int error = AuthValidator.checkUsername(username);
        if (error == 0) {
            error = AuthValidator.checkNewPassword(password, confirm);
        }
        if (error != 0) {
            fail(error);
            return;
        }
        loading.setValue(true);
        AppExecutors.io().execute(() -> {
            boolean ok = repository.register(username, password);
            result.postValue(new Event<>(new Result(ok,
                    ok ? R.string.msg_register_ok : R.string.err_username_taken, username)));
            loading.postValue(false);
        });
    }

    private void fail(int messageRes) {
        result.setValue(new Event<>(new Result(false, messageRes, null)));
    }
}
