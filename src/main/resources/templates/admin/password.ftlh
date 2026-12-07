<#import "/admin/layout.ftlh" as layout>
<@layout.page title="修改密码">
<div class="panel">
    <form class="form" method="post" action="${rc.contextPath}/admin/password">
        <div class="form-row">
            <label class="form-label" for="oldPassword">原密码</label>
            <input class="form-input" id="oldPassword" name="oldPassword" type="password" autocomplete="current-password" required>
        </div>
        <div class="form-row">
            <label class="form-label" for="newPassword">新密码</label>
            <input class="form-input" id="newPassword" name="newPassword" type="password" autocomplete="new-password" minlength="6" required>
        </div>
        <div class="form-row">
            <label class="form-label" for="confirmPassword">再输一遍新密码</label>
            <input class="form-input" id="confirmPassword" name="confirmPassword" type="password" autocomplete="new-password" minlength="6" required>
        </div>
        <div class="form-actions">
            <button type="submit" class="btn btn-primary">保存</button>
        </div>
    </form>
</div>
</@layout.page>
