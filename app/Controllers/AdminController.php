<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Core\Auth;
use App\Core\Controller;
use App\Core\Database;
use App\Core\Session;
use App\Models\AdminStats;
use App\Models\User;

final class AdminController extends Controller
{
    public function dashboard(): void
    {
        Auth::requireAdmin();
        $this->view('admin/dashboard', ['stats' => AdminStats::dashboard()]);
    }

    public function users(): void
    {
        Auth::requireAdmin();
        $this->view('admin/users', ['users' => User::allForAdmin()]);
    }

    public function banUser(): void
    {
        Auth::requireAdmin();
        User::setBan((int)$_POST['user_id'], (bool)$_POST['banned']);
        Session::flash('status', 'User status updated.');
        $this->redirect('/admin/users');
    }

    public function reports(): void
    {
        Auth::requireAdmin();
        $this->view('admin/reports', ['reports' => AdminStats::reports()]);
    }

    public function resolveReport(): void
    {
        Auth::requireAdmin();
        $stmt = Database::pdo()->prepare('UPDATE reports SET status = :status, resolved_at = NOW() WHERE id = :id');
        $stmt->execute(['status' => $_POST['status'], 'id' => (int)$_POST['report_id']]);
        Session::flash('status', 'Report updated.');
        $this->redirect('/admin/reports');
    }

    public function settings(): void
    {
        Auth::requireAdmin();
        $this->view('admin/settings');
    }
}
