package main

import (
	"strings"
	"sync"
	"syscall"
	"time"
	"unsafe"
)

const (
	sampleInterval = 50 * time.Millisecond
	windowTimeout  = 12 * time.Second
	gwOwner        = 4
	swRestore      = 9
)

var (
	user32                   = syscall.NewLazyDLL("user32.dll")
	allowSetForegroundWindow = user32.NewProc("AllowSetForegroundWindow")
	enumWindows              = user32.NewProc("EnumWindows")
	getForegroundWindow      = user32.NewProc("GetForegroundWindow")
	getWindow                = user32.NewProc("GetWindow")
	getWindowText            = user32.NewProc("GetWindowTextW")
	getWindowPID             = user32.NewProc("GetWindowThreadProcessId")
	isWindowVisible          = user32.NewProc("IsWindowVisible")
	isIconic                 = user32.NewProc("IsIconic")
	setForegroundWindow      = user32.NewProc("SetForegroundWindow")
	showWindowAsync          = user32.NewProc("ShowWindowAsync")
)

type windowSearch struct {
	pid  uint32
	hwnd uintptr
}

// EnumWindows calls back synchronously; serialize queries so no Go pointer
// needs to be passed through Win32 as the callback parameter.
var searchMu sync.Mutex
var query windowSearch

var windowCallback = syscall.NewCallback(func(hwnd, _ uintptr) uintptr {
	var pid uint32
	getWindowPID.Call(hwnd, uintptr(unsafe.Pointer(&pid)))
	if pid != query.pid {
		return 1
	}
	visible, _, _ := isWindowVisible.Call(hwnd)
	owner, _, _ := getWindow.Call(hwnd, gwOwner)
	if visible == 0 || owner != 0 {
		return 1
	}
	var title [128]uint16
	n, _, _ := getWindowText.Call(hwnd, uintptr(unsafe.Pointer(&title[0])), uintptr(len(title)))
	if n == 0 || !strings.HasPrefix(syscall.UTF16ToString(title[:]), "Potions and Dungeons") {
		return 1
	}
	query.hwnd = hwnd
	return 0
})

func locateGameWindow(pid int) uintptr {
	searchMu.Lock()
	defer searchMu.Unlock()
	query = windowSearch{pid: uint32(pid)}
	enumWindows.Call(windowCallback, 0)
	return query.hwnd
}

// Windows may decline the request if another app is now handling input. Make
// only one foreground request and never make the game permanently topmost.
func activateOnLaunch(pid int, stop <-chan struct{}) <-chan struct{} {
	allowSetForegroundWindow.Call(uintptr(pid))
	done := make(chan struct{})
	go func() {
		defer close(done)
		ticker := time.NewTicker(sampleInterval)
		defer ticker.Stop()
		timeout := time.NewTimer(windowTimeout)
		defer timeout.Stop()
		for {
			select {
			case <-stop:
				return
			case <-timeout.C:
				return
			case <-ticker.C:
			}
			hwnd := locateGameWindow(pid)
			if hwnd == 0 {
				continue
			}
			select {
			case <-stop:
				return
			default:
			}
			foreground, _, _ := getForegroundWindow.Call()
			if foreground != hwnd {
				if minimized, _, _ := isIconic.Call(hwnd); minimized != 0 {
					showWindowAsync.Call(hwnd, swRestore)
				}
				setForegroundWindow.Call(hwnd)
			}
			return
		}
	}()
	return done
}
