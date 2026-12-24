import { http } from '@/utils/request'
import type { UserPublicProfile } from '@/types/user'

export function getUserPublicProfileApi(id: number) {
  return http.get<UserPublicProfile>(`/user/user/${id}`)
}
