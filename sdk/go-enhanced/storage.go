package flagentenhanced

import (
	"encoding/json"
	"fmt"
	"os"
	"path/filepath"
	"sync"
)

// snapshotStorage is an interface for storing and loading snapshots
type snapshotStorage interface {
	// Save saves a snapshot to storage
	Save(snapshot *flagSnapshot) error

	// Load loads a snapshot from storage
	Load() (*flagSnapshot, error)

	// Clear removes all stored snapshots
	Clear() error
}

// inMemorySnapshotStorage is an in-memory snapshot storage
type inMemorySnapshotStorage struct {
	mu       sync.RWMutex
	snapshot *flagSnapshot
}

// newInMemorySnapshotStorage creates a new in-memory snapshot storage
func newInMemorySnapshotStorage() *inMemorySnapshotStorage {
	return &inMemorySnapshotStorage{}
}

// Save saves a snapshot to memory
func (s *inMemorySnapshotStorage) Save(snapshot *flagSnapshot) error {
	s.mu.Lock()
	defer s.mu.Unlock()

	s.snapshot = snapshot
	return nil
}

// Load loads a snapshot from memory
func (s *inMemorySnapshotStorage) Load() (*flagSnapshot, error) {
	s.mu.RLock()
	defer s.mu.RUnlock()

	if s.snapshot == nil {
		return nil, nil
	}

	return s.snapshot, nil
}

// Clear removes the stored snapshot
func (s *inMemorySnapshotStorage) Clear() error {
	s.mu.Lock()
	defer s.mu.Unlock()

	s.snapshot = nil
	return nil
}

// fileSnapshotStorage is a file-based snapshot storage
type fileSnapshotStorage struct {
	mu       sync.RWMutex
	dirPath  string
	filename string
}

// newFileSnapshotStorage creates a new file-based snapshot storage
func newFileSnapshotStorage(dirPath string) *fileSnapshotStorage {
	return &fileSnapshotStorage{
		dirPath:  dirPath,
		filename: "snapshot.json",
	}
}

// Save saves a snapshot to file
func (s *fileSnapshotStorage) Save(snapshot *flagSnapshot) error {
	s.mu.Lock()
	defer s.mu.Unlock()

	// Create directory if it doesn't exist
	if err := os.MkdirAll(s.dirPath, 0755); err != nil {
		return fmt.Errorf("failed to create storage directory: %w", err)
	}

	// Serialize snapshot to JSON
	data, err := json.Marshal(snapshot)
	if err != nil {
		return fmt.Errorf("failed to marshal snapshot: %w", err)
	}

	// Write to file
	filePath := filepath.Join(s.dirPath, s.filename)
	if err := os.WriteFile(filePath, data, 0644); err != nil {
		return fmt.Errorf("failed to write snapshot file: %w", err)
	}

	return nil
}

// Load loads a snapshot from file
func (s *fileSnapshotStorage) Load() (*flagSnapshot, error) {
	s.mu.RLock()
	defer s.mu.RUnlock()

	filePath := filepath.Join(s.dirPath, s.filename)

	// Check if file exists
	if _, err := os.Stat(filePath); os.IsNotExist(err) {
		return nil, nil // No cached snapshot
	}

	// Read file
	data, err := os.ReadFile(filePath)
	if err != nil {
		return nil, fmt.Errorf("failed to read snapshot file: %w", err)
	}

	// Deserialize snapshot
	var snapshot flagSnapshot
	if err := json.Unmarshal(data, &snapshot); err != nil {
		return nil, fmt.Errorf("failed to unmarshal snapshot: %w", err)
	}

	return &snapshot, nil
}

// Clear removes the snapshot file
func (s *fileSnapshotStorage) Clear() error {
	s.mu.Lock()
	defer s.mu.Unlock()

	filePath := filepath.Join(s.dirPath, s.filename)

	// Check if file exists
	if _, err := os.Stat(filePath); os.IsNotExist(err) {
		return nil // Nothing to clear
	}

	// Remove file
	if err := os.Remove(filePath); err != nil {
		return fmt.Errorf("failed to remove snapshot file: %w", err)
	}

	return nil
}
