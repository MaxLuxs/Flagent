package flagentenhanced

import (
	"context"
	"fmt"
	"time"

	flagent "github.com/MaxLuxs/Flagent/sdk/go"
)

// snapshotFetcher fetches flag snapshots from the server
type snapshotFetcher struct {
	client *flagent.Client
}

// newSnapshotFetcher creates a new snapshot fetcher
func newSnapshotFetcher(client *flagent.Client) *snapshotFetcher {
	return &snapshotFetcher{
		client: client,
	}
}

// FetchSnapshot fetches a fresh snapshot from the server
func (f *snapshotFetcher) FetchSnapshot(ctx context.Context, ttlMs int64) (*flagSnapshot, error) {
	// Get snapshot from server (using export endpoint)
	serverSnapshot, err := f.client.GetSnapshot(ctx)
	if err != nil {
		return nil, fmt.Errorf("failed to fetch snapshot: %w", err)
	}

	// Convert to local snapshot format
	localSnapshot := &flagSnapshot{
		Flags:     make(map[int64]*localFlag),
		FetchedAt: time.Now().UnixMilli(),
		TTLMs:     ttlMs,
		Revision:  getRevision(serverSnapshot),
	}

	// Convert flags (api.Flag uses Id, Segments, Variants - value types)
	for _, serverFlag := range serverSnapshot.Flags {
		if serverFlag.Id == 0 {
			continue
		}

		localFlag := &localFlag{
			ID:          serverFlag.Id,
			Key:         serverFlag.Key,
			Enabled:     serverFlag.Enabled,
			Description: serverFlag.Description,
			EntityType:  serverFlag.GetEntityType(),
			Segments:    make([]*localSegment, 0),
			Variants:    make([]*localVariant, 0),
		}

		// Convert segments
		for _, serverSegment := range serverFlag.Segments {
			if serverSegment.Id == 0 {
				continue
			}

			localSegment := &localSegment{
				ID:             serverSegment.Id,
				FlagID:         serverFlag.Id,
				Rank:           int(serverSegment.Rank),
				RolloutPercent: int(serverSegment.RolloutPercent),
				Description:    serverSegment.Description,
				Constraints:    make([]*localConstraint, 0),
				Distributions:  make([]*localDistribution, 0),
			}

			// Convert constraints
			for _, serverConstraint := range serverSegment.Constraints {
				if serverConstraint.Id == 0 {
					continue
				}

				localConstraint := &localConstraint{
					ID:       serverConstraint.Id,
					Property: serverConstraint.Property,
					Operator: serverConstraint.Operator,
					Value:    serverConstraint.Value,
				}

				localSegment.Constraints = append(localSegment.Constraints, localConstraint)
			}

			// Convert distributions
			for _, serverDist := range serverSegment.Distributions {
				if serverDist.Id == 0 {
					continue
				}

				variantKey := ""
				if serverDist.VariantKey.IsSet() && serverDist.VariantKey.Get() != nil {
					variantKey = *serverDist.VariantKey.Get()
				}

				localDist := &localDistribution{
					ID:         serverDist.Id,
					VariantID:  serverDist.VariantID,
					VariantKey: variantKey,
					Percent:    int(serverDist.Percent),
				}

				localSegment.Distributions = append(localSegment.Distributions, localDist)
			}

			localFlag.Segments = append(localFlag.Segments, localSegment)
		}

		// Convert variants
		for _, serverVariant := range serverFlag.Variants {
			if serverVariant.Id == 0 {
				continue
			}

			attachment := make(map[string]interface{})
			if serverVariant.Attachment != nil {
				for k, v := range serverVariant.Attachment {
					attachment[k] = v
				}
			}

			localVariant := &localVariant{
				ID:         serverVariant.Id,
				FlagID:     serverFlag.Id,
				Key:        serverVariant.Key,
				Attachment: attachment,
			}

			localFlag.Variants = append(localFlag.Variants, localVariant)
		}

		localSnapshot.Flags[localFlag.ID] = localFlag
	}

	return localSnapshot, nil
}

// getRevision extracts revision from server snapshot
func getRevision(snapshot *flagent.FlagSnapshot) string {
	if snapshot.Revision == nil {
		return ""
	}
	return *snapshot.Revision
}
