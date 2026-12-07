import { ScrollView } from 'react-native'
import { listPlans } from '@/data/plans'
import { useQuery } from '@/state/useQuery'
import { EmptyState, ErrorText, Loading } from '@/ui/components'
import { KnowledgeMap } from '@/ui/KnowledgeMap'
import { space } from '@/ui/theme'

/** Every plan (archived too) grouped into regions of knowledge. */
export default function KnowledgeMapScreen() {
  const { data, error } = useQuery((d) => listPlans(d, { status: null, order: 'studied' }), 'knowledge-map')
  if (!data) return error ? <ErrorText message={error} /> : <Loading />
  if (data.length === 0) return <EmptyState icon="git-network-outline" title="Nothing to map yet" message="Add or sync some plans and they will appear here, grouped by subject." />
  return (
    <ScrollView contentContainerStyle={{ padding: space.lg, paddingBottom: space.xl * 2 }}>
      <KnowledgeMap plans={data} />
    </ScrollView>
  )
}
