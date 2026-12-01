<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Core\Auth;
use App\Core\Controller;
use App\Core\Jwt;
use App\Core\Security;
use App\Core\Session;
use App\Models\User;

final class AuthController extends Controller
{
    public function showRegister(): void { $this->view('auth/register'); }
    public function showLogin(): void { $this->view('auth/login'); }
    public function showForgot(): void { $this->view('auth/forgot'); }
    public function showReset(): void { $this->view('auth/reset'); }

    public function register(): void
    {
        $name = trim((string)$_POST['name']);
        $username = Security::slug((string)$_POST['username']);
        $email = strtolower(trim((string)$_POST['email']));
        $password = (string)$_POST['password'];
        if (!filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($password) < 8) {
            Session::flash('status', 'Use a valid email and at least 8 password characters.');
            $this->redirect('/register');
        }
        $id = User::create(compact('name', 'username', 'email', 'password'));
        $user = User::find($id);
        Auth::login($user);
        $this->logMail($email, 'Verify your email', url('/verify?token=' . $user['verification_token']));
        Session::flash('status', 'Account created. Verification link was written to data/mail.log.');
        $this->redirect('/');
    }

    public function login(): void
    {
        $user = User::findByEmail(strtolower(trim((string)$_POST['email'])));
        if (!$user || !password_verify((string)$_POST['password'], $user['password_hash']) || (bool)$user['is_banned']) {
            Session::flash('status', 'Invalid login or account unavailable.');
            $this->redirect('/login');
        }
        Auth::login($user);
        $_SESSION['api_token'] = Jwt::encode(['sub' => (int)$user['id']]);
        $this->redirect('/');
    }

    public function logout(): void
    {
        Auth::logout();
        $this->redirect('/login');
    }

    public function verifyEmail(): void
    {
        User::verify((string)($_GET['token'] ?? ''));
        Session::flash('status', 'Email verified.');
        $this->redirect('/');
    }

    public function forgot(): void
    {
        $token = User::setResetToken((string)$_POST['email']);
        if ($token) {
            $this->logMail((string)$_POST['email'], 'Reset password', url('/reset-password?token=' . $token));
        }
        Session::flash('status', 'If the email exists, a reset link was written to data/mail.log.');
        $this->redirect('/login');
    }

    public function reset(): void
    {
        $ok = User::resetPassword((string)$_POST['token'], (string)$_POST['password']);
        Session::flash('status', $ok ? 'Password reset. Please log in.' : 'Reset link expired.');
        $this->redirect('/login');
    }

    public function changePassword(): void
    {
        $user = Auth::requireUser();
        if (!password_verify((string)$_POST['current_password'], $user['password_hash'])) {
            Session::flash('status', 'Current password was incorrect.');
            $this->redirect('/profile/edit');
        }
        User::changePassword((int)$user['id'], (string)$_POST['password']);
        Session::flash('status', 'Password updated.');
        $this->redirect('/profile/edit');
    }

    private function logMail(string $to, string $subject, string $body): void
    {
        $line = '[' . date('c') . "] To: {$to} | {$subject} | {$body}\n";
        file_put_contents((string)config('mail.log_file'), $line, FILE_APPEND);
    }
}
